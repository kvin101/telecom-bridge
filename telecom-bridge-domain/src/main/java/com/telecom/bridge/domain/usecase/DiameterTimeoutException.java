package com.telecom.bridge.domain.usecase;

public class DiameterTimeoutException extends RuntimeException {

    public DiameterTimeoutException(String message) {
        super(message);
    }
}
