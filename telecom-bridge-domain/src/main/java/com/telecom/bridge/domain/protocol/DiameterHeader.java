package com.telecom.bridge.domain.protocol;

public record DiameterHeader(
        int version,
        int messageLength,
        int commandFlags,
        int commandCode,
        int applicationId,
        long hopByHopId,
        long endToEndId
) {

    public boolean isRequest() {
        return (commandFlags & DiameterConstants.FLAG_REQUEST) != 0;
    }

    public static DiameterHeader of(
            int commandCode,
            int commandFlags,
            int applicationId,
            long hopByHopId,
            long endToEndId,
            int messageLength
    ) {
        return new DiameterHeader(
                DiameterConstants.VERSION,
                messageLength,
                commandFlags,
                commandCode,
                applicationId,
                hopByHopId,
                endToEndId
        );
    }
}
