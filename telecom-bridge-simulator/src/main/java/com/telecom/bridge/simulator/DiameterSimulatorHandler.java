package com.telecom.bridge.simulator;

import com.telecom.bridge.domain.protocol.Avp;
import com.telecom.bridge.domain.protocol.DiameterConstants;
import com.telecom.bridge.domain.protocol.DiameterHeader;
import com.telecom.bridge.domain.protocol.DiameterMessage;
import com.telecom.bridge.infrastructure.diameter.DiameterMessageFactory;
import com.telecom.bridge.infrastructure.diameter.codec.DiameterMessageDecoder;
import com.telecom.bridge.infrastructure.diameter.codec.DiameterMessageEncoder;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.SimpleChannelInboundHandler;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

public class DiameterSimulatorHandler extends SimpleChannelInboundHandler<byte[]> {

    private static final Logger log = LoggerFactory.getLogger(DiameterSimulatorHandler.class);

    private final DiameterMessageDecoder decoder = new DiameterMessageDecoder();
    private final DiameterMessageEncoder encoder = new DiameterMessageEncoder();
    private final DiameterMessageFactory messageFactory;
    private final long responseDelayMs;

    public DiameterSimulatorHandler(long responseDelayMs) {
        this.responseDelayMs = responseDelayMs;
        this.messageFactory = new DiameterMessageFactory(
                "simulator.local",
                "local",
                "gateway.local",
                "local",
                "TelecomBridgeSimulator"
        );
    }

    @Override
    protected void channelRead0(ChannelHandlerContext ctx, byte[] frame) {
        DiameterMessage message = decoder.decode(frame);
        int commandCode = message.header().commandCode();
        long hopByHopId = message.header().hopByHopId();
        long endToEndId = message.header().endToEndId();

        if (commandCode == DiameterConstants.CMD_CER && message.header().isRequest()) {
            byte[] cea = buildCea(hopByHopId, endToEndId);
            ctx.writeAndFlush(cea);
            log.info("Responded CEA hopByHopId={}", hopByHopId);
            return;
        }

        if (commandCode == DiameterConstants.CMD_DWR && message.header().isRequest()) {
            DiameterMessage dwa = messageFactory.createDwa(hopByHopId, endToEndId);
            ctx.writeAndFlush(encoder.encode(dwa));
            return;
        }

        if (commandCode == DiameterConstants.CMD_CCR && message.header().isRequest()) {
            String sessionId = message.findAvp(DiameterConstants.AVP_SESSION_ID)
                    .map(DiameterMessageFactory::readUtf8)
                    .orElse("simulator.local;session");

            ctx.executor().schedule(() -> {
                DiameterMessage cca = messageFactory.createCca(hopByHopId, endToEndId, sessionId);
                ctx.writeAndFlush(encoder.encode(cca));
                log.debug("Responded CCA hopByHopId={}", hopByHopId);
            }, responseDelayMs, TimeUnit.MILLISECONDS);
        }
    }

    private byte[] buildCea(long hopByHopId, long endToEndId) {
        List<Avp> avps = new ArrayList<>();
        avps.add(Avp.utf8String(DiameterConstants.AVP_ORIGIN_HOST, "simulator.local"));
        avps.add(Avp.utf8String(DiameterConstants.AVP_ORIGIN_REALM, "local"));
        avps.add(Avp.unsigned32(DiameterConstants.AVP_RESULT_CODE, DiameterConstants.RESULT_SUCCESS));
        avps.add(Avp.unsigned32(DiameterConstants.AVP_VENDOR_ID, 0));
        avps.add(Avp.unsigned32(DiameterConstants.AVP_AUTH_APPLICATION_ID, DiameterConstants.APP_CREDIT_CONTROL));
        avps.add(Avp.utf8String(DiameterConstants.AVP_PRODUCT_NAME, "TelecomBridgeSimulator"));

        DiameterMessage message = DiameterMessage.builder()
                .header(DiameterHeader.of(
                        DiameterConstants.CMD_CEA,
                        0,
                        0,
                        hopByHopId,
                        endToEndId,
                        0
                ))
                .avps(avps)
                .build();

        DiameterHeader header = DiameterHeader.of(
                DiameterConstants.CMD_CEA,
                0,
                0,
                hopByHopId,
                endToEndId,
                message.totalLength()
        );

        return new DiameterMessage(header, avps).encode();
    }
}
