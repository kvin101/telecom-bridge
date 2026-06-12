package com.telecom.bridge.infrastructure.diameter;

import com.telecom.bridge.domain.model.ChargeRequest;
import com.telecom.bridge.domain.protocol.DiameterMessage;
import com.telecom.bridge.domain.usecase.DiameterUnavailableException;
import io.micrometer.core.instrument.Gauge;
import io.micrometer.core.instrument.MeterRegistry;
import io.netty.channel.EventLoopGroup;
import io.netty.channel.nio.NioEventLoopGroup;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import reactor.core.publisher.Mono;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

public class DiameterConnectionPool {
    private static final Logger log = LoggerFactory.getLogger(DiameterConnectionPool.class);

    private final List<DiameterConnection> connections;
    private final AtomicInteger roundRobinIndex = new AtomicInteger(0);
    private final EventLoopGroup eventLoopGroup;

    DiameterConnectionPool(
            List<DiameterConnection> connections,
            EventLoopGroup eventLoopGroup,
            MeterRegistry meterRegistry
    ) {
        this.connections = connections;
        this.eventLoopGroup = eventLoopGroup;
        registerMetrics(meterRegistry);
    }

    public DiameterConnectionPool(
            int poolSize,
            String host,
            int port,
            DiameterMessageFactory messageFactory,
            CorrelationEngine correlationEngine,
            HopByHopIdGenerator idGenerator,
            Duration timeout,
            MeterRegistry meterRegistry
    ) {
        this.eventLoopGroup = new NioEventLoopGroup(poolSize);
        this.connections = new ArrayList<>(poolSize);

        for (int i = 0; i < poolSize; i++) {
            connections.add(new DiameterConnection(
                    host,
                    port,
                    messageFactory,
                    correlationEngine,
                    idGenerator,
                    timeout,
                    eventLoopGroup,
                    this::onConnectionDisconnect
            ));
        }

        registerMetrics(meterRegistry);
    }

    private void registerMetrics(MeterRegistry meterRegistry) {
        if (meterRegistry == null) {
            return;
        }
        Gauge.builder("gateway.diameter.pool.size", connections, List::size).register(meterRegistry);
        Gauge.builder("gateway.diameter.pool.active", this, DiameterConnectionPool::getActiveCount).register(meterRegistry);
    }

    public void startAll() {
        for (DiameterConnection conn : connections) {
            conn.connect(1);
        }
    }

    private void onConnectionDisconnect(DiameterConnection conn) {
        log.warn("Diameter connection dropped, scheduling reconnect...");
        eventLoopGroup.submit(() -> conn.connect(1));
    }

    public Mono<DiameterMessage> sendChargeRequest(ChargeRequest request) {
        DiameterConnection conn = acquireConnection();
        if (conn == null) {
            return Mono.error(new DiameterUnavailableException("No active Diameter connections in pool"));
        }
        return conn.sendChargeRequest(request);
    }

    private DiameterConnection acquireConnection() {
        int start = roundRobinIndex.getAndUpdate(i -> (i + 1) % connections.size());
        for (int i = 0; i < connections.size(); i++) {
            int idx = (start + i) % connections.size();
            DiameterConnection conn = connections.get(idx);
            if (conn.isConnected()) {
                return conn;
            }
        }
        return null;
    }

    public boolean hasActiveConnection() {
        return getActiveCount() > 0;
    }

    private int getActiveCount() {
        int count = 0;
        for (DiameterConnection conn : connections) {
            if (conn.isConnected()) {
                count++;
            }
        }
        return count;
    }

    public void close() {
        for (DiameterConnection conn : connections) {
            conn.close();
        }
        eventLoopGroup.shutdownGracefully();
    }
}