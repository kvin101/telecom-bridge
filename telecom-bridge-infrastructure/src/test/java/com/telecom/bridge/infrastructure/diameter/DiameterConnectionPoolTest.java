package com.telecom.bridge.infrastructure.diameter;

import com.telecom.bridge.domain.model.ChargeRequest;
import com.telecom.bridge.domain.protocol.DiameterMessage;
import com.telecom.bridge.domain.usecase.DiameterUnavailableException;
import io.netty.channel.nio.NioEventLoopGroup;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DiameterConnectionPoolTest {

    @Mock
    private DiameterConnection activeConnection;

    @Mock
    private DiameterConnection inactiveConnection;

    @Mock
    private DiameterMessage diameterMessage;

    private DiameterConnectionPool pool;

    @AfterEach
    void tearDown() {
        if (pool != null) {
            pool.close();
        }
    }

    @Test
    void routesRequestToActiveConnection() {
        when(activeConnection.isConnected()).thenReturn(true);
        when(inactiveConnection.isConnected()).thenReturn(false);
        when(activeConnection.sendChargeRequest(any())).thenReturn(Mono.just(diameterMessage));

        pool = new DiameterConnectionPool(
                List.of(inactiveConnection, activeConnection),
                new NioEventLoopGroup(1),
                null
        );

        ChargeRequest request = new ChargeRequest("918589034213", 100, "voice.local");

        StepVerifier.create(pool.sendChargeRequest(request))
                .expectNext(diameterMessage)
                .verifyComplete();

        verify(activeConnection).sendChargeRequest(request);
    }

    @Test
    void failsWhenNoActiveConnections() {
        when(inactiveConnection.isConnected()).thenReturn(false);

        pool = new DiameterConnectionPool(
                List.of(inactiveConnection),
                new NioEventLoopGroup(1),
                null
        );

        StepVerifier.create(pool.sendChargeRequest(new ChargeRequest("918589034213", 100, "voice.local")))
                .expectError(DiameterUnavailableException.class)
                .verify();
    }

    @Test
    void reportsActiveConnectionPresence() {
        when(activeConnection.isConnected()).thenReturn(true);
        when(inactiveConnection.isConnected()).thenReturn(false);

        pool = new DiameterConnectionPool(
                List.of(inactiveConnection, activeConnection),
                new NioEventLoopGroup(1),
                null
        );

        org.junit.jupiter.api.Assertions.assertTrue(pool.hasActiveConnection());
    }
}
