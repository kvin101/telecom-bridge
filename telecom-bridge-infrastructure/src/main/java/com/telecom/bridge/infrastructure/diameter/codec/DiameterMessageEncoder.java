package com.telecom.bridge.infrastructure.diameter.codec;

import com.telecom.bridge.domain.protocol.DiameterMessage;

public final class DiameterMessageEncoder {

    public byte[] encode(DiameterMessage message) {
        return message.encode();
    }
}
