package com.telecom.bridge.infrastructure.diameter;

import com.telecom.bridge.domain.protocol.DiameterConstants;
import com.telecom.bridge.domain.protocol.DiameterHeader;
import com.telecom.bridge.domain.protocol.DiameterMessage;
import org.junit.jupiter.api.Test;
import reactor.core.publisher.Sinks;
import reactor.test.StepVerifier;

import java.time.Duration;
import java.util.List;

class CorrelationEngineTest {

    @Test
    void completesRegisteredRequest() {
        CorrelationEngine engine = new CorrelationEngine(null);
        Sinks.One<DiameterMessage> sink = engine.register(42L);

        DiameterMessage cca = new DiameterMessage(
                DiameterHeader.of(DiameterConstants.CMD_CCA, 0, 4, 42L, 1L, 20),
                List.of()
        );

        StepVerifier.create(sink.asMono())
                .then(() -> engine.complete(42L, cca))
                .expectNext(cca)
                .verifyComplete();
    }

    @Test
    void removePreventsCompletion() {
        CorrelationEngine engine = new CorrelationEngine(null);
        Sinks.One<DiameterMessage> sink = engine.register(99L);
        engine.remove(99L);

        StepVerifier.create(sink.asMono().timeout(Duration.ofMillis(100)))
                .expectError()
                .verify();
    }
}
