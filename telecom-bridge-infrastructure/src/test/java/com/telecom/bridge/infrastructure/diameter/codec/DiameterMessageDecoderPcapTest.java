package com.telecom.bridge.infrastructure.diameter.codec;

import com.telecom.bridge.domain.protocol.DiameterConstants;
import com.telecom.bridge.domain.protocol.DiameterMessage;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DiameterMessageDecoderPcapTest {

    private final DiameterMessageDecoder decoder = new DiameterMessageDecoder();

    @Test
    void decodesCcrFramesFromPcap() throws Exception {
        List<byte[]> payloads = PcapTestSupport.extractDiameterPayloads("trace08042026144.pcap");
        assertFalse(payloads.isEmpty(), "PCAP must contain Diameter payloads");

        boolean foundCcr = false;
        for (byte[] payload : payloads) {
            DiameterMessage message = decoder.decode(payload);
            if (message.header().commandCode() == DiameterConstants.CMD_CCR && message.header().isRequest()) {
                foundCcr = true;
                assertTrue(message.header().hopByHopId() > 0);
                assertTrue(message.findAvp(DiameterConstants.AVP_SESSION_ID).isPresent());
                assertEquals(DiameterConstants.APP_CREDIT_CONTROL, message.header().applicationId());
            }
        }

        assertTrue(foundCcr, "PCAP must contain at least one CCR frame");
    }

    @Test
    void roundTripPreservesHeaderFromPcapCcr() throws Exception {
        List<byte[]> payloads = PcapTestSupport.extractDiameterPayloads("trace08042026144.pcap");
        DiameterMessageEncoder encoder = new DiameterMessageEncoder();

        for (byte[] payload : payloads) {
            DiameterMessage decoded = decoder.decode(payload);
            if (decoded.header().commandCode() == DiameterConstants.CMD_CCR) {
                int diameterLength = decoded.header().messageLength();
                byte[] reencoded = encoder.encode(decoded);
                assertEquals(diameterLength, reencoded.length, "Re-encoded CCR length must match Diameter header");
                for (int i = 0; i < diameterLength; i++) {
                    assertEquals(payload[i], reencoded[i], "Byte mismatch at index " + i);
                }
                return;
            }
        }
    }
}
