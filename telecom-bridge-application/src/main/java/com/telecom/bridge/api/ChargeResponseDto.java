package com.telecom.bridge.api;

public record ChargeResponseDto(
        int resultCode,
        String msisdn,
        long hopByHopId,
        String sessionId
) {
}
