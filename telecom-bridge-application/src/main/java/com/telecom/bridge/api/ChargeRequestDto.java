package com.telecom.bridge.api;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;

public record ChargeRequestDto(
        @NotBlank String msisdn,
        @Positive long requestedUnits,
        @NotBlank String serviceContextId
) {
}
