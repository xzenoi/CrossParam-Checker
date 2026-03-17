package attack;

import burp.api.montoya.MontoyaApi;
import burp.api.montoya.http.message.requests.HttpRequest;
import injection.MarkerParser;
import injection.PayloadInjector;
import model.AttackResult;
import model.InjectionPosition;
import model.ParameterModel;
import model.PayloadEntry;
import model.ResourcePoolConfig;

import java.util.List;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.BiConsumer;

public class AttackRunner implements Runnable {

    public enum State { PENDING, RUNNING, PAUSED, FINISHED, STOPPED, ERROR }

    private final HttpRequest originalRequest;
    private final List<ParameterModel> enabledParams;
    private final ResourcePoolConfig poolConfig;
    private final MontoyaApi api;
    private final BiConsumer<AttackResult, Integer> resultCallback;
    private final Runnable finishedCallback;
    private final int totalRequests;

    private final AtomicBoolean stopFlag = new AtomicBoolean(false);
    private final AtomicBoolean pauseFlag = new AtomicBoolean(false);
    private final Object pauseLock = new Object();
    private volatile ExecutorService executor;
    private volatile State state = State.PENDING;
    private final AtomicInteger completedCount = new AtomicInteger(0);

    public AttackRunner(HttpRequest originalRequest, List<ParameterModel> enabledParams,
                        ResourcePoolConfig poolConfig, MontoyaApi api,
                        BiConsumer<AttackResult, Integer> resultCallback,
                        Runnable finishedCallback) {
        this.originalRequest = originalRequest;
        this.enabledParams = enabledParams;
        this.poolConfig = poolConfig;
        this.api = api;
        this.resultCallback = resultCallback;
        this.finishedCallback = finishedCallback;
        this.totalRequests = calculateTotalRequests();
    }

    private int calculateTotalRequests() {
        int total = 0;
        for (ParameterModel param : enabledParams) {
            List<PayloadEntry> entries = param.getFinalPayloadEntries();
            for (PayloadEntry entry : entries) {
                int positions = MarkerParser.parse(entry.markersToUse()).size();
                total += positions;
            }
        }
        return total;
    }

    public int getTotalRequests() {
        return totalRequests;
    }

    public State getState() {
        return state;
    }

    @Override
    public void run() {
        state = State.RUNNING;
        RequestSender sender = new RequestSender(api);
        PayloadInjector injector = new PayloadInjector();
        AtomicInteger requestNumber = new AtomicInteger(1);

        try {
            int concurrency = poolConfig.maxConcurrentRequests();
            if (concurrency <= 1) {
                runSequential(sender, injector, requestNumber);
            } else {
                runParallel(sender, injector, requestNumber, concurrency);
            }

            if (!stopFlag.get()) {
                state = State.FINISHED;
            } else {
                state = State.STOPPED;
            }
        } catch (Exception e) {
            state = State.ERROR;
            api.logging().logToError("AttackRunner error: " + e.getMessage());
            api.logging().logToError(stackTraceToString(e));
        } finally {
            if (finishedCallback != null) {
                finishedCallback.run();
            }
        }
    }

    private void runSequential(RequestSender sender, PayloadInjector injector,
                                AtomicInteger requestNumber) throws Exception {
        for (ParameterModel param : enabledParams) {
            if (stopFlag.get()) return;

            List<PayloadEntry> entries = param.getFinalPayloadEntries();

            for (PayloadEntry entry : entries) {
                String markers = entry.markersToUse();
                List<InjectionPosition> positions = MarkerParser.parse(markers);

                for (int posIdx = 0; posIdx < positions.size(); posIdx++) {
                    if (stopFlag.get()) return;
                    waitIfPaused();
                    applyDelay();

                    String markerPos = MarkerParser.getSinglePositionMarkers(markers, posIdx);
                    HttpRequest modified = injector.inject(
                            originalRequest, param, entry.payload(), markers, posIdx);
                    int reqNum = requestNumber.getAndIncrement();
                    AttackResult result = sender.send(
                            modified, reqNum, param.getName(), markerPos, entry.payload());
                    int completed = completedCount.incrementAndGet();
                    resultCallback.accept(result, completed);
                }
            }
        }
    }

    private void runParallel(RequestSender sender, PayloadInjector injector,
                              AtomicInteger requestNumber, int concurrency) throws Exception {
        executor = Executors.newFixedThreadPool(concurrency);

        try {
            for (ParameterModel param : enabledParams) {
                if (stopFlag.get()) break;

                List<PayloadEntry> entries = param.getFinalPayloadEntries();

                for (PayloadEntry entry : entries) {
                    String markers = entry.markersToUse();
                    List<InjectionPosition> positions = MarkerParser.parse(markers);

                    for (int posIdx = 0; posIdx < positions.size(); posIdx++) {
                        if (stopFlag.get()) break;
                        waitIfPaused();

                        final int capturedPosIdx = posIdx;
                        final String markerPos = MarkerParser.getSinglePositionMarkers(markers, posIdx);
                        executor.submit(() -> {
                            if (stopFlag.get()) return;
                            try {
                                waitIfPaused();
                                applyDelay();

                                HttpRequest modified = injector.inject(
                                        originalRequest, param, entry.payload(),
                                        markers, capturedPosIdx);
                                int reqNum = requestNumber.getAndIncrement();
                                AttackResult result = sender.send(
                                        modified, reqNum, param.getName(),
                                        markerPos, entry.payload());
                                int completed = completedCount.incrementAndGet();
                                resultCallback.accept(result, completed);
                            } catch (Exception e) {
                                api.logging().logToError("Parallel task error: " + e.getMessage());
                                api.logging().logToError(stackTraceToString(e));
                            }
                        });
                    }
                }
            }

            executor.shutdown();
            while (!executor.awaitTermination(1, TimeUnit.SECONDS)) {
                if (stopFlag.get()) {
                    executor.shutdownNow();
                    break;
                }
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            if (executor != null) executor.shutdownNow();
        }
    }

    private void waitIfPaused() {
        synchronized (pauseLock) {
            while (pauseFlag.get() && !stopFlag.get()) {
                try {
                    pauseLock.wait();
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    return;
                }
            }
        }
    }

    private void applyDelay() {
        if (poolConfig.delayMs() <= 0) return;

        try {
            if (poolConfig.randomDelay()) {
                long delay = ThreadLocalRandom.current().nextLong(0, poolConfig.delayMs() + 1);
                Thread.sleep(delay);
            } else {
                Thread.sleep(poolConfig.delayMs());
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    public void pause() {
        pauseFlag.set(true);
        state = State.PAUSED;
    }

    public void resume() {
        synchronized (pauseLock) {
            pauseFlag.set(false);
            state = State.RUNNING;
            pauseLock.notifyAll();
        }
    }

    public void stop() {
        stopFlag.set(true);
        synchronized (pauseLock) {
            pauseFlag.set(false);
            pauseLock.notifyAll();
        }
        if (executor != null) {
            executor.shutdownNow();
        }
        state = State.STOPPED;
    }

    private String stackTraceToString(Exception e) {
        StringBuilder sb = new StringBuilder();
        for (StackTraceElement el : e.getStackTrace()) {
            sb.append("  at ").append(el).append("\n");
        }
        return sb.toString();
    }
}
