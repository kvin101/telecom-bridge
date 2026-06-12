package com.telecom.bridge.infrastructure.diameter;

import java.time.Duration;

public record DiameterClientProperties(
        String host,
        int port,
        String originHost,
        String originRealm,
        String destinationHost,
        String destinationRealm,
        String productName,
        Duration timeout
) {
}
