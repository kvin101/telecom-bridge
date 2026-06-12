package com.telecom.bridge.infrastructure.diameter;

import com.telecom.bridge.domain.model.ChargeRequest;
import com.telecom.bridge.domain.model.ChargeResponse;
import com.telecom.bridge.domain.port.DiameterPort;
import com.telecom.bridge.domain.protocol.DiameterConstants;
import com.telecom.bridge.domain.protocol.DiameterMessage;
import com.telecom.bridge.domain.usecase.DiameterUnavailableException;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import reactor.core.publisher.Mono;

import java.time.Duration;

public class NettyDiameterClient implements DiameterPort, AutoCloseable {

    private final DiameterConnectionPool pool;
    private final Timer diameterLatency;

    public NettyDiameterClient(
            String host,
            int port,
            int poolSize,
            DiameterMessageFactory messageFactory,
            MeterRegistry meterRegistry,
            Duration timeout
    ) {
        CorrelationEngine correlationEngine = new CorrelationEngine(meterRegistry);
        HopByHopIdGenerator idGenerator = new HopByHopIdGenerator();
        this.diameterLatency = meterRegistry != null
                ? Timer.builder("diameter.latency").register(meterRegistry)
                : null;
        this.pool = new DiameterConnectionPool(
                poolSize <= 0 ? Math.max(1, Runtime.getRuntime().availableProcessors()) : poolSize,
                host,
                port,
                messageFactory,
                correlationEngine,
                idGenerator,
                timeout,
                meterRegistry
        );
    }

    public void start() {
        pool.startAll();
    }

    @Override
    public Mono<ChargeResponse> charge(ChargeRequest request) {
        if (!isConnected()) {
            return Mono.error(new DiameterUnavailableException("Diameter peer is not connected"));
        }

        Timer.Sample sample = diameterLatency != null ? Timer.start() : null;

        return pool.sendChargeRequest(request)
                .map(message -> toChargeResponse(message, request.msisdn()))
                .doOnSuccess(response -> {
                    if (sample != null) {
                        sample.stop(diameterLatency);
                    }
                });
    }

    private ChargeResponse toChargeResponse(DiameterMessage message, String msisdn) {
        int resultCode = message.findAvp(DiameterConstants.AVP_RESULT_CODE)
                .map(DiameterMessageFactory::readUnsigned32)
                .orElse(-1);
        String sessionId = message.findAvp(DiameterConstants.AVP_SESSION_ID)
                .map(DiameterMessageFactory::readUtf8)
                .orElse("");

        return new ChargeResponse(resultCode, msisdn, message.header().hopByHopId(), sessionId);
    }

    @Override
    public boolean isConnected() {
        return pool.hasActiveConnection();
    }

    @Override
    public void close() {
        pool.close();
    }
}
