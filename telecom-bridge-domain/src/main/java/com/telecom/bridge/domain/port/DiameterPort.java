package com.telecom.bridge.domain.port;

import com.telecom.bridge.domain.model.ChargeRequest;
import com.telecom.bridge.domain.model.ChargeResponse;
import reactor.core.publisher.Mono;

public interface DiameterPort {

    Mono<ChargeResponse> charge(ChargeRequest request);

    boolean isConnected();
}
