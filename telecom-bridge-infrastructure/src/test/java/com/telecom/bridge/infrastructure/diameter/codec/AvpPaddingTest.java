package com.telecom.bridge.infrastructure.diameter.codec;

import com.telecom.bridge.domain.protocol.Avp;
import com.telecom.bridge.domain.protocol.DiameterConstants;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class AvpPaddingTest {

    @Test
    void padsUtf8AvpToFourByteBoundary() {
        Avp avp = Avp.utf8String(DiameterConstants.AVP_ORIGIN_HOST, "abc");
        byte[] encoded = avp.encode();
        assertEquals(0, encoded.length % 4);
        assertEquals(12, encoded.length);
    }

    @Test
    void unsigned32AvpHasNoPadding() {
        Avp avp = Avp.unsigned32(DiameterConstants.AVP_RESULT_CODE, 2001);
        assertEquals(12, avp.encodedLength());
    }
}
