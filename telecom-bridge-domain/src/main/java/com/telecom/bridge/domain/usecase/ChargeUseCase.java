package com.telecom.bridge.domain.usecase;

import com.telecom.bridge.domain.model.ChargeRequest;
import com.telecom.bridge.domain.model.ChargeResponse;
import com.telecom.bridge.domain.port.DiameterPort;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.reactor.circuitbreaker.operator.CircuitBreakerOperator;
import reactor.core.publisher.Mono;
import reactor.util.retry.Retry;

import java.time.Duration;

public class ChargeUseCase {

    private final DiameterPort diameterPort;
    private final CircuitBreaker circuitBreaker;

    public ChargeUseCase(DiameterPort diameterPort, CircuitBreaker circuitBreaker) {
        this.diameterPort = diameterPort;
        this.circuitBreaker = circuitBreaker;
    }

    public Mono<ChargeResponse> execute(ChargeRequest request) {
        if (!diameterPort.isConnected()) {
            return Mono.error(new DiameterUnavailableException("Diameter peer is not connected"));
        }
        return Mono.defer(() -> diameterPort.charge(request))
                .retryWhen(Retry.backoff(2, Duration.ofMillis(50))
                        .filter(e -> e instanceof java.io.IOException || e instanceof DiameterUnavailableException))
                .transformDeferred(CircuitBreakerOperator.of(circuitBreaker))
                .onErrorMap(
                        io.github.resilience4j.circuitbreaker.CallNotPermittedException.class,
                        e -> new DiameterUnavailableException("Diameter peer is failing or slow")
                );
    }
}
