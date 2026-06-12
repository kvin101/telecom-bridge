package com.telecom.bridge.infrastructure.diameter.codec;

import io.netty.buffer.ByteBuf;
import io.netty.channel.ChannelHandlerContext;
import io.netty.handler.codec.ByteToMessageDecoder;

import java.util.List;

public class DiameterFrameDecoder extends ByteToMessageDecoder {

    @Override
    protected void decode(ChannelHandlerContext ctx, ByteBuf in, List<Object> out) {
        if (in.readableBytes() < 4) {
            return;
        }

        in.markReaderIndex();
        in.readByte(); // version
        int length = ((in.readByte() & 0xFF) << 16) | ((in.readByte() & 0xFF) << 8) | (in.readByte() & 0xFF);

        if (length < 20) {
            in.resetReaderIndex();
            throw new IllegalStateException("Invalid Diameter message length: " + length);
        }

        if (in.readableBytes() < length - 4) {
            in.resetReaderIndex();
            return;
        }

        in.resetReaderIndex();
        byte[] frame = new byte[length];
        in.readBytes(frame);
        out.add(frame);
    }
}
