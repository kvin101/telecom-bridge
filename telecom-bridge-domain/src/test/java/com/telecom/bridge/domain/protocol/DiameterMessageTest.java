package com.telecom.bridge.domain.protocol;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class DiameterMessageTest {

    @Test
    void encodesHeaderLengthCorrectly() {
        Avp resultCode = Avp.unsigned32(DiameterConstants.AVP_RESULT_CODE, 2001);
        DiameterMessage message = DiameterMessage.builder()
                .header(DiameterHeader.of(DiameterConstants.CMD_CEA, 0, 0, 1L, 2L, 0))
                .avp(resultCode)
                .build();

        DiameterHeader header = DiameterHeader.of(
                DiameterConstants.CMD_CEA,
                0,
                0,
                1L,
                2L,
                message.totalLength()
        );
        DiameterMessage finalMessage = new DiameterMessage(header, List.of(resultCode));
        byte[] encoded = finalMessage.encode();

        assertEquals(1, encoded[0]);
        int length = ((encoded[1] & 0xFF) << 16) | ((encoded[2] & 0xFF) << 8) | (encoded[3] & 0xFF);
        assertEquals(finalMessage.totalLength(), length);
    }
}
