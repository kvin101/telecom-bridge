package com.telecom.bridge.application.idempotency;

import com.telecom.bridge.domain.model.ChargeResponse;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

import java.util.concurrent.ConcurrentHashMap;

@Component
public class IdempotencyEngine {

    private final ConcurrentHashMap<String, Mono<ChargeResponse>> cache = new ConcurrentHashMap<>();

    public Mono<ChargeResponse> process(String idempotencyKey, Mono<ChargeResponse> action) {
        if (idempotencyKey == null || idempotencyKey.isBlank()) {
            return action;
        }

        return cache.computeIfAbsent(idempotencyKey, key ->
                action.cache()
                        .doOnError(e -> cache.remove(key))
        );
    }
}