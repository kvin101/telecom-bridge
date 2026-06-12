package com.telecom.bridge.infrastructure.diameter.codec;

import com.telecom.bridge.domain.protocol.Avp;
import com.telecom.bridge.domain.protocol.DiameterConstants;
import com.telecom.bridge.domain.protocol.DiameterHeader;
import com.telecom.bridge.domain.protocol.DiameterMessage;

import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.List;

public final class DiameterMessageDecoder {

    public DiameterMessage decode(byte[] payload) {
        if (payload.length < DiameterConstants.HEADER_LENGTH) {
            throw new IllegalArgumentException("Payload too short for Diameter header");
        }

        ByteBuffer buffer = ByteBuffer.wrap(payload);
        int version = buffer.get() & 0xFF;
        int length = ((buffer.get() & 0xFF) << 16) | ((buffer.get() & 0xFF) << 8) | (buffer.get() & 0xFF);
        int commandFlags = buffer.get() & 0xFF;
        int commandCode = ((buffer.get() & 0xFF) << 16) | ((buffer.get() & 0xFF) << 8) | (buffer.get() & 0xFF);
        int applicationId = buffer.getInt();
        long hopByHopId = buffer.getInt() & 0xFFFFFFFFL;
        long endToEndId = buffer.getInt() & 0xFFFFFFFFL;

        DiameterHeader header = new DiameterHeader(
                version,
                length,
                commandFlags,
                commandCode,
                applicationId,
                hopByHopId,
                endToEndId
        );

        List<Avp> avps = new ArrayList<>();
        while (buffer.position() < length) {
            avps.add(decodeAvp(buffer));
        }

        return new DiameterMessage(header, avps);
    }

    private Avp decodeAvp(ByteBuffer buffer) {
        int start = buffer.position();
        int code = buffer.getInt();
        int flags = buffer.get() & 0xFF;
        int avpLength = ((buffer.get() & 0xFF) << 16) | ((buffer.get() & 0xFF) << 8) | (buffer.get() & 0xFF);

        boolean vendorSpecific = (flags & 0x80) != 0;
        if (vendorSpecific) {
            buffer.getInt();
        }

        int dataLength = avpLength - (vendorSpecific ? 12 : 8);
        buffer.position(buffer.position() + dataLength);

        int paddedLength = Avp.padToFour(avpLength);
        byte[] raw = new byte[paddedLength];
        buffer.position(start);
        buffer.get(raw);
        return Avp.fromRawEncoded(raw);
    }
}
