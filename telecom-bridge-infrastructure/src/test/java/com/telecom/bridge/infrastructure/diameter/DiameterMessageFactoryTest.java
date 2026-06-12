package com.telecom.bridge.infrastructure.diameter;

import com.telecom.bridge.domain.model.ChargeRequest;
import com.telecom.bridge.domain.protocol.DiameterConstants;
import com.telecom.bridge.domain.protocol.DiameterMessage;
import com.telecom.bridge.infrastructure.diameter.codec.DiameterMessageDecoder;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DiameterMessageFactoryTest {

    private final DiameterMessageFactory factory = new DiameterMessageFactory(
            "gateway.local", "local", "simulator.local", "local", "TelecomBridgeGateway"
    );

    @Test
    void createsCerAndRoundTrips() {
        DiameterMessage cer = factory.createCer(100L, 200L);
        byte[] encoded = cer.encode();

        DiameterMessage decoded = new DiameterMessageDecoder().decode(encoded);
        assertEquals(DiameterConstants.CMD_CER, decoded.header().commandCode());
        assertTrue(decoded.header().isRequest());
        assertEquals(100L, decoded.header().hopByHopId());
    }

    @Test
    void createsCcrWithMsisdnSubscriptionId() {
        ChargeRequest request = new ChargeRequest("918589034213", 100, "voice@local");
        DiameterMessage ccr = factory.createCcr(request, 300L, 400L, 0);

        assertEquals(DiameterConstants.APP_CREDIT_CONTROL, ccr.header().applicationId());
        assertTrue(ccr.findAvp(DiameterConstants.AVP_SUBSCRIPTION_ID).isPresent());
    }
}
