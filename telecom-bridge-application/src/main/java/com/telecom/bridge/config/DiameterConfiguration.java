package com.telecom.bridge.config;

import com.telecom.bridge.domain.usecase.ChargeUseCase;
import com.telecom.bridge.infrastructure.diameter.DiameterMessageFactory;
import com.telecom.bridge.infrastructure.diameter.NettyDiameterClient;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerConfig;
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import io.micrometer.core.instrument.MeterRegistry;
import jakarta.annotation.PreDestroy;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Duration;

@Configuration
@EnableConfigurationProperties(DiameterProperties.class)
public class DiameterConfiguration {

    private NettyDiameterClient diameterClient;

    @Bean
    public DiameterMessageFactory diameterMessageFactory(DiameterProperties properties) {
        return new DiameterMessageFactory(
                properties.getOriginHost(),
                properties.getOriginRealm(),
                properties.getDestinationHost(),
                properties.getDestinationRealm(),
                properties.getProductName()
        );
    }

    @Bean
    public NettyDiameterClient nettyDiameterClient(
            DiameterProperties properties,
            DiameterMessageFactory messageFactory,
            MeterRegistry meterRegistry
    ) {
        diameterClient = new NettyDiameterClient(
                properties.getHost(),
                properties.getPort(),
                properties.getPoolSize(),
                messageFactory,
                meterRegistry,
                properties.timeout()
        );
        diameterClient.start();
        return diameterClient;
    }

    @Bean
    public CircuitBreaker diameterCircuitBreaker() {
        CircuitBreakerConfig config = CircuitBreakerConfig.custom()
                .failureRateThreshold(50)
                .slowCallRateThreshold(50)
                .slowCallDurationThreshold(Duration.ofMillis(500))
                .permittedNumberOfCallsInHalfOpenState(10)
                .maxWaitDurationInHalfOpenState(Duration.ofSeconds(5))
                .slidingWindowType(CircuitBreakerConfig.SlidingWindowType.COUNT_BASED)
                .slidingWindowSize(500)
                .minimumNumberOfCalls(100)
                .waitDurationInOpenState(Duration.ofSeconds(5))
                .build();
        return CircuitBreakerRegistry.of(config).circuitBreaker("diameter");
    }

    @Bean
    public ChargeUseCase chargeUseCase(NettyDiameterClient diameterClient, CircuitBreaker circuitBreaker) {
        return new ChargeUseCase(diameterClient, circuitBreaker);
    }

    @PreDestroy
    public void shutdown() {
        if (diameterClient != null) {
            diameterClient.close();
        }
    }
}
