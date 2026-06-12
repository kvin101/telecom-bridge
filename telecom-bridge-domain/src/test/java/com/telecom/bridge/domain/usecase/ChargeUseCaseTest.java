package com.telecom.bridge.domain.usecase;

import com.telecom.bridge.domain.model.ChargeRequest;
import com.telecom.bridge.domain.model.ChargeResponse;
import com.telecom.bridge.domain.port.DiameterPort;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.util.concurrent.atomic.AtomicInteger;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ChargeUseCaseTest {

    @Mock
    private DiameterPort diameterPort;

    private CircuitBreaker circuitBreaker = CircuitBreaker.ofDefaults("test");

    private ChargeUseCase chargeUseCase;

    @org.junit.jupiter.api.BeforeEach
    void setUp() {
        chargeUseCase = new ChargeUseCase(diameterPort, circuitBreaker);
    }

    @Test
    void executesChargeWhenConnected() {
        ChargeRequest request = new ChargeRequest("918589034213", 100, "voice@local");
        ChargeResponse response = new ChargeResponse(2001, "918589034213", 42L, "session-1");

        when(diameterPort.isConnected()).thenReturn(true);
        when(diameterPort.charge(request)).thenReturn(Mono.just(response));

        StepVerifier.create(chargeUseCase.execute(request))
                .expectNext(response)
                .verifyComplete();

        verify(diameterPort).charge(request);
    }

    @Test
    void failsFastWhenDisconnected() {
        ChargeRequest request = new ChargeRequest("918589034213", 100, "voice@local");
        when(diameterPort.isConnected()).thenReturn(false);

        StepVerifier.create(chargeUseCase.execute(request))
                .expectError(DiameterUnavailableException.class)
                .verify();
    }

    @Test
    void propagatesTimeoutFromDiameterPort() {
        ChargeRequest request = new ChargeRequest("918589034213", 100, "voice@local");
        when(diameterPort.isConnected()).thenReturn(true);
        when(diameterPort.charge(any())).thenReturn(Mono.error(new DiameterTimeoutException("timeout")));

        StepVerifier.create(chargeUseCase.execute(request))
                .expectError(DiameterTimeoutException.class)
                .verify();
    }

    @Test
    void retriesTransientUnavailableErrors() {
        ChargeRequest request = new ChargeRequest("918589034213", 100, "voice@local");
        ChargeResponse response = new ChargeResponse(2001, "918589034213", 42L, "session-1");
        AtomicInteger attempts = new AtomicInteger();

        when(diameterPort.isConnected()).thenReturn(true);
        when(diameterPort.charge(request)).thenAnswer(invocation -> Mono.defer(() -> {
            if (attempts.incrementAndGet() == 1) {
                return Mono.error(new DiameterUnavailableException("down"));
            }
            return Mono.just(response);
        }));

        StepVerifier.create(chargeUseCase.execute(request))
                .expectNext(response)
                .verifyComplete();

        verify(diameterPort, times(2)).charge(request);
    }

    @Test
    void failsFastWhenCircuitBreakerIsOpen() {
        circuitBreaker.transitionToOpenState();
        ChargeRequest request = new ChargeRequest("918589034213", 100, "voice@local");
        when(diameterPort.isConnected()).thenReturn(true);

        StepVerifier.create(chargeUseCase.execute(request))
                .expectError(DiameterUnavailableException.class)
                .verify();
    }
}
