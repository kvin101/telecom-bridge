package com.telecom.bridge.domain.protocol;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

public final class DiameterMessage {

    private final DiameterHeader header;
    private final List<Avp> avps;

    public DiameterMessage(DiameterHeader header, List<Avp> avps) {
        this.header = header;
        this.avps = List.copyOf(avps);
    }

    public DiameterHeader header() {
        return header;
    }

    public List<Avp> avps() {
        return avps;
    }

    public Optional<Avp> findAvp(int code) {
        return avps.stream().filter(avp -> avp.code() == code).findFirst();
    }

    public int bodyLength() {
        int total = 0;
        for (Avp avp : avps) {
            total += avp.encodedLength();
        }
        return total;
    }

    public int totalLength() {
        return DiameterConstants.HEADER_LENGTH + bodyLength();
    }

    public byte[] encode() {
        int totalLength = totalLength();
        byte[] message = new byte[totalLength];
        encodeHeader(message, totalLength);
        int offset = DiameterConstants.HEADER_LENGTH;
        for (Avp avp : avps) {
            byte[] encoded = avp.encode();
            System.arraycopy(encoded, 0, message, offset, encoded.length);
            offset += encoded.length;
        }
        return message;
    }

    private void encodeHeader(byte[] message, int totalLength) {
        message[0] = (byte) header.version();
        message[1] = (byte) ((totalLength >> 16) & 0xFF);
        message[2] = (byte) ((totalLength >> 8) & 0xFF);
        message[3] = (byte) (totalLength & 0xFF);
        message[4] = (byte) header.commandFlags();
        message[5] = (byte) ((header.commandCode() >> 16) & 0xFF);
        message[6] = (byte) ((header.commandCode() >> 8) & 0xFF);
        message[7] = (byte) (header.commandCode() & 0xFF);
        message[8] = (byte) ((header.applicationId() >> 24) & 0xFF);
        message[9] = (byte) ((header.applicationId() >> 16) & 0xFF);
        message[10] = (byte) ((header.applicationId() >> 8) & 0xFF);
        message[11] = (byte) (header.applicationId() & 0xFF);
        message[12] = (byte) ((header.hopByHopId() >> 24) & 0xFF);
        message[13] = (byte) ((header.hopByHopId() >> 16) & 0xFF);
        message[14] = (byte) ((header.hopByHopId() >> 8) & 0xFF);
        message[15] = (byte) (header.hopByHopId() & 0xFF);
        message[16] = (byte) ((header.endToEndId() >> 24) & 0xFF);
        message[17] = (byte) ((header.endToEndId() >> 16) & 0xFF);
        message[18] = (byte) ((header.endToEndId() >> 8) & 0xFF);
        message[19] = (byte) (header.endToEndId() & 0xFF);
    }

    public static Builder builder() {
        return new Builder();
    }

    public static final class Builder {
        private DiameterHeader header;
        private final List<Avp> avps = new ArrayList<>();

        public Builder header(DiameterHeader header) {
            this.header = header;
            return this;
        }

        public Builder avp(Avp avp) {
            avps.add(avp);
            return this;
        }

        public Builder avps(List<Avp> avps) {
            this.avps.addAll(avps);
            return this;
        }

        public DiameterMessage build() {
            if (header == null) {
                throw new IllegalStateException("Header is required");
            }
            return new DiameterMessage(header, Collections.unmodifiableList(avps));
        }
    }
}
