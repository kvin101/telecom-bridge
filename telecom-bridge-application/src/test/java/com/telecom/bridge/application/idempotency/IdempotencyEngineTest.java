package com.telecom.bridge.application.idempotency;

import com.telecom.bridge.domain.model.ChargeResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import reactor.core.publisher.Mono;

import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class IdempotencyEngineTest {

    private IdempotencyEngine engine;

    @BeforeEach
    void setUp() {
        engine = new IdempotencyEngine();
    }

    @Test
    void returnsCachedResultForDuplicateKey() {
        AtomicInteger calls = new AtomicInteger();
        Mono<ChargeResponse> action = Mono.defer(() -> {
            calls.incrementAndGet();
            return Mono.just(new ChargeResponse(2001, "918589034213", 42L, "session-1"));
        });

        ChargeResponse first = engine.process("key-abc", action).block();
        ChargeResponse second = engine.process("key-abc", Mono.just(new ChargeResponse(9999, "x", 1L, "y"))).block();

        assertEquals(2001, first.resultCode());
        assertEquals(2001, second.resultCode());
        assertEquals(1, calls.get());
    }

    @Test
    void bypassesCacheWhenKeyMissingOrBlank() {
        AtomicInteger calls = new AtomicInteger();
        Mono<ChargeResponse> action = Mono.fromCallable(() -> {
            calls.incrementAndGet();
            return new ChargeResponse(2001, "918589034213", 42L, "session-1");
        });

        engine.process(null, action).block();
        engine.process("   ", action).block();

        assertEquals(2, calls.get());
    }

    @Test
    void evictsFailedRequestSoRetryCanProceed() {
        assertThrows(
                RuntimeException.class,
                () -> engine.process("retry-key", Mono.error(new RuntimeException("boom"))).block()
        );

        AtomicInteger calls = new AtomicInteger();
        Mono<ChargeResponse> retry = Mono.fromCallable(() -> {
            calls.incrementAndGet();
            return new ChargeResponse(2001, "918589034213", 42L, "session-1");
        });

        ChargeResponse response = engine.process("retry-key", retry).block();

        assertEquals(2001, response.resultCode());
        assertEquals(1, calls.get());
    }
}
