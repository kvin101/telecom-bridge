package com.telecom.bridge.domain.protocol;

import java.util.Arrays;
import java.util.Objects;

public final class Avp {

    private final int code;
    private final int vendorId;
    private final boolean vendorSpecific;
    private final byte[] data;
    private final byte[] rawEncoded;

    private Avp(int code, int vendorId, boolean vendorSpecific, byte[] data, byte[] rawEncoded) {
        this.code = code;
        this.vendorId = vendorId;
        this.vendorSpecific = vendorSpecific;
        this.data = data;
        this.rawEncoded = rawEncoded;
    }

    public static Avp of(int code, byte[] data) {
        return new Avp(code, 0, false, Objects.requireNonNull(data), null);
    }

    public static Avp ofVendor(int code, int vendorId, byte[] data) {
        return new Avp(code, vendorId, true, Objects.requireNonNull(data), null);
    }

    public static Avp fromRawEncoded(byte[] rawEncoded) {
        Objects.requireNonNull(rawEncoded);
        int code = ((rawEncoded[0] & 0xFF) << 24) | ((rawEncoded[1] & 0xFF) << 16)
                | ((rawEncoded[2] & 0xFF) << 8) | (rawEncoded[3] & 0xFF);
        boolean vendorSpecific = (rawEncoded[4] & 0x80) != 0;
        int avpLength = ((rawEncoded[5] & 0xFF) << 16) | ((rawEncoded[6] & 0xFF) << 8) | (rawEncoded[7] & 0xFF);
        int vendorId = 0;
        int dataOffset = 8;
        if (vendorSpecific) {
            vendorId = ((rawEncoded[8] & 0xFF) << 24) | ((rawEncoded[9] & 0xFF) << 16)
                    | ((rawEncoded[10] & 0xFF) << 8) | (rawEncoded[11] & 0xFF);
            dataOffset = 12;
        }
        int dataLength = avpLength - dataOffset;
        byte[] data = new byte[dataLength];
        System.arraycopy(rawEncoded, dataOffset, data, 0, dataLength);
        byte[] exact = new byte[Avp.padToFour(avpLength)];
        System.arraycopy(rawEncoded, 0, exact, 0, exact.length);
        return new Avp(code, vendorId, vendorSpecific, data, exact);
    }

    public static Avp unsigned32(int code, long value) {
        byte[] data = new byte[4];
        data[0] = (byte) ((value >> 24) & 0xFF);
        data[1] = (byte) ((value >> 16) & 0xFF);
        data[2] = (byte) ((value >> 8) & 0xFF);
        data[3] = (byte) (value & 0xFF);
        return of(code, data);
    }

    public static Avp utf8String(int code, String value) {
        return of(code, value.getBytes(java.nio.charset.StandardCharsets.UTF_8));
    }

    public static Avp grouped(int code, Avp... children) {
        int total = 0;
        for (Avp child : children) {
            total += child.encodedLength();
        }
        byte[] grouped = new byte[total];
        int offset = 0;
        for (Avp child : children) {
            byte[] encoded = child.encode();
            System.arraycopy(encoded, 0, grouped, offset, encoded.length);
            offset += encoded.length;
        }
        return of(code, grouped);
    }

    public int code() {
        return code;
    }

    public int vendorId() {
        return vendorId;
    }

    public boolean vendorSpecific() {
        return vendorSpecific;
    }

    public byte[] data() {
        return data;
    }

    public int encodedLength() {
        int base = 8 + data.length;
        if (vendorSpecific) {
            base += 4;
        }
        return padToFour(base);
    }

    public byte[] encode() {
        if (rawEncoded != null) {
            return rawEncoded.clone();
        }
        int length = encodedLength();
        byte[] out = new byte[length];
        out[0] = (byte) ((code >> 24) & 0xFF);
        out[1] = (byte) ((code >> 16) & 0xFF);
        out[2] = (byte) ((code >> 8) & 0xFF);
        out[3] = (byte) (code & 0xFF);

        int flags = vendorSpecific ? 0x80 : 0x00;
        out[4] = (byte) flags;
        out[5] = (byte) ((length >> 16) & 0xFF);
        out[6] = (byte) ((length >> 8) & 0xFF);
        out[7] = (byte) (length & 0xFF);

        int offset = 8;
        if (vendorSpecific) {
            out[offset] = (byte) ((vendorId >> 24) & 0xFF);
            out[offset + 1] = (byte) ((vendorId >> 16) & 0xFF);
            out[offset + 2] = (byte) ((vendorId >> 8) & 0xFF);
            out[offset + 3] = (byte) (vendorId & 0xFF);
            offset += 4;
        }

        System.arraycopy(data, 0, out, offset, data.length);
        return out;
    }

    public static int padToFour(int length) {
        int remainder = length % 4;
        return remainder == 0 ? length : length + (4 - remainder);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof Avp avp)) {
            return false;
        }
        return code == avp.code
                && vendorId == avp.vendorId
                && vendorSpecific == avp.vendorSpecific
                && Arrays.equals(data, avp.data);
    }

    @Override
    public int hashCode() {
        int result = Objects.hash(code, vendorId, vendorSpecific);
        result = 31 * result + Arrays.hashCode(data);
        return result;
    }
}
