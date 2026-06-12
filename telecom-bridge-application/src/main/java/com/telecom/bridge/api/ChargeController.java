package com.telecom.bridge.api;

import com.telecom.bridge.application.idempotency.IdempotencyEngine;
import com.telecom.bridge.domain.model.ChargeRequest;
import com.telecom.bridge.domain.model.ChargeResponse;
import com.telecom.bridge.domain.usecase.ChargeUseCase;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;

@RestController
@RequestMapping(path = "/api/v1", produces = MediaType.APPLICATION_JSON_VALUE)
public class ChargeController {

    private static final Logger log = LoggerFactory.getLogger(ChargeController.class);

    private final ChargeUseCase chargeUseCase;
    private final Timer httpLatency;
    private final IdempotencyEngine idempotencyEngine;

    public ChargeController(ChargeUseCase chargeUseCase, MeterRegistry meterRegistry, IdempotencyEngine idempotencyEngine) {
        this.chargeUseCase = chargeUseCase;
        this.idempotencyEngine = idempotencyEngine;
        this.httpLatency = Timer.builder("http.latency").register(meterRegistry);
    }

    @PostMapping(path = "/charge", consumes = MediaType.APPLICATION_JSON_VALUE)
    public Mono<ChargeResponseDto> charge(
            @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey,
            @Valid @RequestBody ChargeRequestDto request
    ) {
        Timer.Sample sample = Timer.start();
        MDC.put("msisdn", request.msisdn());
        if (idempotencyKey != null) {
            MDC.put("idempotency_key", idempotencyKey);
        }

        ChargeRequest domainRequest = new ChargeRequest(
                request.msisdn(),
                request.requestedUnits(),
                request.serviceContextId()
        );

        return idempotencyEngine.process(
                idempotencyKey,
                Mono.defer(() -> chargeUseCase.execute(domainRequest))
        )
                .map(this::toDto)
                .doOnSuccess(response -> {
                    MDC.put("hop_by_hop_id", String.valueOf(response.hopByHopId()));
                    log.info("Charge completed resultCode={} hopByHopId={}", response.resultCode(), response.hopByHopId());
                })
                .doOnError(error -> log.error("Charge failed msisdn={}", request.msisdn(), error))
                .doFinally(signal -> {
                    sample.stop(httpLatency);
                    MDC.remove("msisdn");
                    MDC.remove("idempotency_key");
                    MDC.remove("hop_by_hop_id");
                });
    }

    private ChargeResponseDto toDto(ChargeResponse response) {
        return new ChargeResponseDto(
                response.resultCode(),
                response.msisdn(),
                response.hopByHopId(),
                response.sessionId()
        );
    }
}
