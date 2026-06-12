package com.telecom.bridge.domain.model;

public record ChargeResponse(
        int resultCode,
        String msisdn,
        long hopByHopId,
        String sessionId
) {

    public boolean isSuccess() {
        return resultCode == 2001;
    }
}
