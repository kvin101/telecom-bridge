package com.telecom.bridge.domain.model;

import java.util.Objects;

public record ChargeRequest(
        String msisdn,
        long requestedUnits,
        String serviceContextId
) {

    public ChargeRequest {
        Objects.requireNonNull(msisdn, "msisdn");
        Objects.requireNonNull(serviceContextId, "serviceContextId");
        if (msisdn.isBlank()) {
            throw new IllegalArgumentException("msisdn must not be blank");
        }
        if (requestedUnits <= 0) {
            throw new IllegalArgumentException("requestedUnits must be positive");
        }
    }
}
