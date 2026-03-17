package attack;

import burp.api.montoya.MontoyaApi;
import burp.api.montoya.http.message.requests.HttpRequest;
import burp.api.montoya.http.message.responses.HttpResponse;
import model.AttackResult;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;

public class RequestSender {

    private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("HH:mm:ss");

    private final MontoyaApi api;

    public RequestSender(MontoyaApi api) {
        this.api = api;
    }

    public AttackResult send(HttpRequest request, int requestNumber,
                             String paramName, String markerPosition, String payload) {
        String timeOfDay = LocalTime.now().format(TIME_FORMAT);
        long startTime = System.currentTimeMillis();
        try {
            HttpResponse response = api.http().sendRequest(request).response();
            long elapsed = System.currentTimeMillis() - startTime;

            byte[] requestBytes = request.toByteArray().getBytes();
            byte[] responseBytes = response.toByteArray().getBytes();

            return new AttackResult(
                    requestNumber,
                    paramName,
                    markerPosition,
                    payload,
                    String.valueOf(response.statusCode()),
                    response.body().length(),
                    elapsed,
                    timeOfDay,
                    requestBytes,
                    responseBytes
            );
        } catch (Exception e) {
            long elapsed = System.currentTimeMillis() - startTime;
            api.logging().logToError("Request error for param=" + paramName + " payload=" + payload);
            api.logging().logToError(e.getMessage());
            api.logging().logToError(stackTraceToString(e));

            byte[] requestBytes;
            try {
                requestBytes = request.toByteArray().getBytes();
            } catch (Exception ex) {
                requestBytes = new byte[0];
            }

            return new AttackResult(
                    requestNumber,
                    paramName,
                    markerPosition,
                    payload,
                    "ERROR",
                    0,
                    elapsed,
                    timeOfDay,
                    requestBytes,
                    new byte[0]
            );
        }
    }

    private String stackTraceToString(Exception e) {
        StringBuilder sb = new StringBuilder();
        for (StackTraceElement el : e.getStackTrace()) {
            sb.append("  at ").append(el).append("\n");
        }
        return sb.toString();
    }
}
