package com.telecom.bridge.api;

import com.telecom.bridge.application.idempotency.IdempotencyEngine;
import com.telecom.bridge.domain.model.ChargeResponse;
import com.telecom.bridge.domain.usecase.ChargeUseCase;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.reactive.server.WebTestClient;
import reactor.core.publisher.Mono;

import java.util.concurrent.atomic.AtomicInteger;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ChargeControllerTest {

    @Mock
    private ChargeUseCase chargeUseCase;

    private WebTestClient webTestClient;

    @BeforeEach
    void setUp() {
        IdempotencyEngine idempotencyEngine = new IdempotencyEngine();
        ChargeController controller = new ChargeController(chargeUseCase, new SimpleMeterRegistry(), idempotencyEngine);
        webTestClient = WebTestClient.bindToController(controller)
                .controllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    void returnsChargeResponse() {
        when(chargeUseCase.execute(any())).thenReturn(Mono.just(
                new ChargeResponse(2001, "918589034213", 99L, "gateway.local;abc")
        ));

        webTestClient.post()
                .uri("/api/v1/charge")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue("""
                        {
                          "msisdn": "918589034213",
                          "requestedUnits": 100,
                          "serviceContextId": "voice@local"
                        }
                        """)
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.resultCode").isEqualTo(2001)
                .jsonPath("$.hopByHopId").isEqualTo(99);
    }

    @Test
    void deduplicatesRequestsWithSameIdempotencyKey() {
        AtomicInteger calls = new AtomicInteger();
        when(chargeUseCase.execute(any())).thenAnswer(invocation -> {
            calls.incrementAndGet();
            return Mono.just(new ChargeResponse(2001, "918589034213", 99L, "gateway.local;abc"));
        });

        String body = """
                {
                  "msisdn": "918589034213",
                  "requestedUnits": 100,
                  "serviceContextId": "voice.local"
                }
                """;

        webTestClient.post()
                .uri("/api/v1/charge")
                .header("Idempotency-Key", "charge-123")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(body)
                .exchange()
                .expectStatus().isOk();

        webTestClient.post()
                .uri("/api/v1/charge")
                .header("Idempotency-Key", "charge-123")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(body)
                .exchange()
                .expectStatus().isOk();

        verify(chargeUseCase, times(1)).execute(any());
        org.junit.jupiter.api.Assertions.assertEquals(1, calls.get());
    }

    @Test
    void returnsBadRequestForInvalidPayload() {
        webTestClient.post()
                .uri("/api/v1/charge")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue("""
                        {
                          "msisdn": "",
                          "requestedUnits": 0,
                          "serviceContextId": ""
                        }
                        """)
                .exchange()
                .expectStatus().isBadRequest();
    }
}
