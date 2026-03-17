package model;

public record AttackResult(
    int requestNumber,
    String parameterName,
    String markerPosition,
    String payload,
    String statusCode,
    int responseLength,
    long timeMs,
    String timeOfDay,
    byte[] requestBytes,
    byte[] responseBytes
) {
    /** Returns a copy without heavy byte arrays (for long-term storage in table model). */
    public AttackResult slim() {
        return new AttackResult(requestNumber, parameterName, markerPosition, payload,
                statusCode, responseLength, timeMs, timeOfDay, new byte[0], new byte[0]);
    }
}
