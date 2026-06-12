package com.telecom.bridge.infrastructure.diameter;

import com.telecom.bridge.domain.protocol.DiameterConstants;
import com.telecom.bridge.domain.protocol.DiameterMessage;
import com.telecom.bridge.infrastructure.diameter.codec.DiameterMessageDecoder;
import com.telecom.bridge.infrastructure.diameter.codec.DiameterMessageEncoder;
import io.netty.channel.Channel;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.SimpleChannelInboundHandler;
import io.netty.handler.timeout.IdleState;
import io.netty.handler.timeout.IdleStateEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;

public class DiameterClientHandler extends SimpleChannelInboundHandler<byte[]> {

    private static final Logger log = LoggerFactory.getLogger(DiameterClientHandler.class);

    private final DiameterMessageDecoder decoder = new DiameterMessageDecoder();
    private final DiameterMessageEncoder encoder = new DiameterMessageEncoder();
    private final DiameterMessageFactory messageFactory;
    private final CorrelationEngine correlationEngine;
    private final HopByHopIdGenerator idGenerator;
    private final AtomicReference<ConnectionState> state = new AtomicReference<>(ConnectionState.DISCONNECTED);
    private final Consumer<ConnectionState> stateListener;

    public DiameterClientHandler(
            DiameterMessageFactory messageFactory,
            CorrelationEngine correlationEngine,
            HopByHopIdGenerator idGenerator,
            Consumer<ConnectionState> stateListener
    ) {
        this.messageFactory = messageFactory;
        this.correlationEngine = correlationEngine;
        this.idGenerator = idGenerator;
        this.stateListener = stateListener;
    }

    @Override
    public void channelActive(ChannelHandlerContext ctx) {
        state.set(ConnectionState.CONNECTING);
        stateListener.accept(ConnectionState.CONNECTING);

        long hop = idGenerator.nextHopByHopId();
        long e2e = idGenerator.nextEndToEndId();
        DiameterMessage cer = messageFactory.createCer(hop, e2e);
        ctx.writeAndFlush(encoder.encode(cer));
        state.set(ConnectionState.CER_SENT);
        stateListener.accept(ConnectionState.CER_SENT);
        log.info("Sent CER hopByHopId={}", hop);
    }

    @Override
    protected void channelRead0(ChannelHandlerContext ctx, byte[] frame) {
        DiameterMessage message = decoder.decode(frame);
        int commandCode = message.header().commandCode();
        long hopByHopId = message.header().hopByHopId();

        log.debug("Received Diameter command={} hopByHopId={}", commandCode, hopByHopId);

        if (commandCode == DiameterConstants.CMD_CEA && !message.header().isRequest()) {
            state.set(ConnectionState.ESTABLISHED);
            stateListener.accept(ConnectionState.ESTABLISHED);
            log.info("Diameter connection established");
            return;
        }

        if (commandCode == DiameterConstants.CMD_DWR && message.header().isRequest()) {
            DiameterMessage dwa = messageFactory.createDwa(hopByHopId, message.header().endToEndId());
            ctx.writeAndFlush(encoder.encode(dwa));
            return;
        }

        if (commandCode == DiameterConstants.CMD_DWA) {
            return;
        }

        if (commandCode == DiameterConstants.CMD_CCA) {
            correlationEngine.complete(hopByHopId, message);
        }
    }

    @Override
    public void userEventTriggered(ChannelHandlerContext ctx, Object evt) {
        if (evt instanceof IdleStateEvent idleStateEvent && idleStateEvent.state() == IdleState.WRITER_IDLE) {
            long hop = idGenerator.nextHopByHopId();
            long e2e = idGenerator.nextEndToEndId();
            DiameterMessage dwr = messageFactory.createDwr(hop, e2e);
            ctx.writeAndFlush(encoder.encode(dwr));
            log.debug("Sent DWR hopByHopId={}", hop);
        } else {
            ctx.fireUserEventTriggered(evt);
        }
    }

    @Override
    public void channelInactive(ChannelHandlerContext ctx) {
        state.set(ConnectionState.DISCONNECTED);
        stateListener.accept(ConnectionState.DISCONNECTED);
        log.warn("Diameter connection closed");
    }

    @Override
    public void exceptionCaught(ChannelHandlerContext ctx, Throwable cause) {
        log.error("Diameter client handler error", cause);
        ctx.close();
    }

    public ConnectionState getState() {
        return state.get();
    }

    public void sendCcr(Channel channel, byte[] encodedCcr) {
        channel.writeAndFlush(encodedCcr);
    }
}
