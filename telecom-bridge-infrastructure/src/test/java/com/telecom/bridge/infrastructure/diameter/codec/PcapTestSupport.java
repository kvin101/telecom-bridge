package com.telecom.bridge.infrastructure.diameter.codec;

import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.ArrayList;
import java.util.List;

final class PcapTestSupport {

    private static final int LINKTYPE_LINUX_SLL = 113;
    private static final int LINKTYPE_ETHERNET = 1;

    private PcapTestSupport() {
    }

    static List<byte[]> extractDiameterPayloads(String resourceName) throws Exception {
        byte[] pcapBytes;
        try (InputStream in = PcapTestSupport.class.getClassLoader().getResourceAsStream(resourceName)) {
            if (in == null) {
                throw new IllegalStateException("Resource not found: " + resourceName);
            }
            pcapBytes = in.readAllBytes();
        }

        ByteBuffer buffer = ByteBuffer.wrap(pcapBytes).order(ByteOrder.LITTLE_ENDIAN);
        int magic = buffer.getInt();
        boolean littleEndian = magic == 0xA1B2C3D4 || magic == 0xA1B23C4D;
        if (!littleEndian) {
            buffer.order(ByteOrder.BIG_ENDIAN);
            buffer.position(0);
            magic = buffer.getInt();
        }

        buffer.position(24);
        int linkType = readLinkType(pcapBytes, littleEndian);

        List<byte[]> payloads = new ArrayList<>();
        while (buffer.remaining() >= 16) {
            buffer.getInt();
            buffer.getInt();
            int inclLen = buffer.getInt();
            buffer.getInt();
            if (inclLen <= 0 || buffer.remaining() < inclLen) {
                break;
            }
            byte[] packetData = new byte[inclLen];
            buffer.get(packetData);

            byte[] tcpPayload = extractTcpPayload(packetData, linkType);
            if (tcpPayload != null && tcpPayload.length >= 20 && (tcpPayload[0] & 0xFF) == 1) {
                payloads.add(tcpPayload);
            }
        }
        return payloads;
    }

    private static int readLinkType(byte[] pcapBytes, boolean littleEndian) {
        ByteBuffer header = ByteBuffer.wrap(pcapBytes, 0, 24);
        header.order(littleEndian ? ByteOrder.LITTLE_ENDIAN : ByteOrder.BIG_ENDIAN);
        header.position(20);
        return header.getInt();
    }

    private static byte[] extractTcpPayload(byte[] packetData, int linkType) {
        int ipOffset;
        if (linkType == LINKTYPE_LINUX_SLL) {
            ipOffset = 16;
        } else if (linkType == LINKTYPE_ETHERNET) {
            ipOffset = 14;
        } else {
            return scanForDiameter(packetData);
        }

        if (packetData.length <= ipOffset + 20) {
            return null;
        }

        int version = (packetData[ipOffset] >> 4) & 0xF;
        if (version != 4) {
            return scanForDiameter(packetData);
        }

        int ipHeaderLength = (packetData[ipOffset] & 0xF) * 4;
        int protocol = packetData[ipOffset + 9] & 0xFF;
        if (protocol != 6) {
            return null;
        }

        int tcpOffset = ipOffset + ipHeaderLength;
        if (packetData.length <= tcpOffset + 20) {
            return null;
        }

        int tcpHeaderLength = ((packetData[tcpOffset + 12] >> 4) & 0xF) * 4;
        int payloadOffset = tcpOffset + tcpHeaderLength;
        if (payloadOffset >= packetData.length) {
            return null;
        }

        byte[] payload = new byte[packetData.length - payloadOffset];
        System.arraycopy(packetData, payloadOffset, payload, 0, payload.length);
        return payload;
    }

    private static byte[] scanForDiameter(byte[] packetData) {
        for (int i = 0; i < packetData.length - 20; i++) {
            if ((packetData[i] & 0xFF) != 1) {
                continue;
            }
            int length = ((packetData[i + 1] & 0xFF) << 16)
                    | ((packetData[i + 2] & 0xFF) << 8)
                    | (packetData[i + 3] & 0xFF);
            if (length >= 20 && i + length <= packetData.length) {
                byte[] payload = new byte[length];
                System.arraycopy(packetData, i, payload, 0, length);
                return payload;
            }
        }
        return null;
    }
}
