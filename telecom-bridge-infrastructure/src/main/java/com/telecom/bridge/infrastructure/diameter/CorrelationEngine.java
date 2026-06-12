package com.telecom.bridge.infrastructure.diameter;

import com.telecom.bridge.domain.protocol.DiameterMessage;
import io.micrometer.core.instrument.Gauge;
import io.micrometer.core.instrument.MeterRegistry;
import reactor.core.publisher.Sinks;

import java.util.concurrent.ConcurrentHashMap;

public final class CorrelationEngine {

    private final ConcurrentHashMap<Long, Sinks.One<DiameterMessage>> pendingRequests;

    public CorrelationEngine(MeterRegistry meterRegistry) {
        this.pendingRequests = new ConcurrentHashMap<>(32768, 0.75f, 64);
        if (meterRegistry != null) {
            Gauge.builder("gateway.pending.size", pendingRequests, ConcurrentHashMap::size)
                    .description("Number of pending Diameter requests awaiting CCA")
                    .register(meterRegistry);
        }
    }

    public Sinks.One<DiameterMessage> register(long hopByHopId) {
        Sinks.One<DiameterMessage> sink = Sinks.one();
        pendingRequests.put(hopByHopId, sink);
        return sink;
    }

    public boolean complete(long hopByHopId, DiameterMessage message) {
        Sinks.One<DiameterMessage> sink = pendingRequests.remove(hopByHopId);
        if (sink == null) {
            return false;
        }
        sink.tryEmitValue(message);
        return true;
    }

    public void failAll(Throwable error) {
        pendingRequests.forEach((id, sink) -> sink.tryEmitError(error));
        pendingRequests.clear();
    }

    public void remove(long hopByHopId) {
        pendingRequests.remove(hopByHopId);
    }

    public int size() {
        return pendingRequests.size();
    }
}
