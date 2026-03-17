package model;

import com.fasterxml.jackson.annotation.JsonProperty;

public record ResourcePoolConfig(
    @JsonProperty("maxConcurrentRequests") int maxConcurrentRequests,
    @JsonProperty("delayMs") int delayMs,
    @JsonProperty("randomDelay") boolean randomDelay
) {
    public static ResourcePoolConfig defaultPool() {
        return new ResourcePoolConfig(10, -1, false);
    }
}
