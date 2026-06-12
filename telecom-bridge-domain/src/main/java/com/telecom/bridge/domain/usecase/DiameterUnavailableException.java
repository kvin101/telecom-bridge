package com.telecom.bridge.domain.usecase;

public class DiameterUnavailableException extends RuntimeException {

    public DiameterUnavailableException(String message) {
        super(message);
    }
}
