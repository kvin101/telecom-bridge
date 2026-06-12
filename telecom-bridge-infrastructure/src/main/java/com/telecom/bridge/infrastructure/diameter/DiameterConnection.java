package com.telecom.bridge.infrastructure.diameter;

import com.telecom.bridge.domain.model.ChargeRequest;
import com.telecom.bridge.domain.protocol.DiameterMessage;
import com.telecom.bridge.domain.usecase.DiameterTimeoutException;
import com.telecom.bridge.domain.usecase.DiameterUnavailableException;
import com.telecom.bridge.infrastructure.diameter.codec.DiameterFrameDecoder;
import com.telecom.bridge.infrastructure.diameter.codec.DiameterMessageEncoder;
import com.telecom.bridge.infrastructure.diameter.codec.DiameterMessageToByteEncoder;
import io.netty.bootstrap.Bootstrap;
import io.netty.buffer.PooledByteBufAllocator;
import io.netty.channel.Channel;
import io.netty.channel.ChannelFuture;
import io.netty.channel.ChannelInitializer;
import io.netty.channel.ChannelOption;
import io.netty.channel.EventLoopGroup;
import io.netty.channel.socket.SocketChannel;
import io.netty.channel.socket.nio.NioSocketChannel;
import io.netty.handler.timeout.IdleStateHandler;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import reactor.core.publisher.Mono;
import reactor.core.publisher.Sinks;

import java.time.Duration;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;

public class DiameterConnection {

    private static final Logger log = LoggerFactory.getLogger(DiameterConnection.class);

    private final String host;
    private final int port;
    private final DiameterMessageFactory messageFactory;
    private final CorrelationEngine correlationEngine;
    private final HopByHopIdGenerator idGenerator;
    private final DiameterMessageEncoder encoder = new DiameterMessageEncoder();
    private final Duration timeout;
    private final EventLoopGroup eventLoopGroup;
    private final Consumer<DiameterConnection> onDisconnect;

    private final AtomicReference<ConnectionState> connectionState = new AtomicReference<>(ConnectionState.DISCONNECTED);
    private final AtomicReference<Channel> channelRef = new AtomicReference<>();
    private final AtomicInteger ccRequestNumber = new AtomicInteger(0);

    public DiameterConnection(
            String host,
            int port,
            DiameterMessageFactory messageFactory,
            CorrelationEngine correlationEngine,
            HopByHopIdGenerator idGenerator,
            Duration timeout,
            EventLoopGroup eventLoopGroup,
            Consumer<DiameterConnection> onDisconnect
    ) {
        this.host = host;
        this.port = port;
        this.messageFactory = messageFactory;
        this.correlationEngine = correlationEngine;
        this.idGenerator = idGenerator;
        this.timeout = timeout;
        this.eventLoopGroup = eventLoopGroup;
        this.onDisconnect = onDisconnect;
    }

    public void connect(int attempt) {
        if (connectionState.get() == ConnectionState.ESTABLISHED) {
            return;
        }

        Bootstrap bootstrap = new Bootstrap()
                .group(eventLoopGroup)
                .channel(NioSocketChannel.class)
                .option(ChannelOption.TCP_NODELAY, true)
                .option(ChannelOption.ALLOCATOR, PooledByteBufAllocator.DEFAULT)
                .option(ChannelOption.CONNECT_TIMEOUT_MILLIS, 5000)
                .handler(new ChannelInitializer<SocketChannel>() {
                    @Override
                    protected void initChannel(SocketChannel ch) {
                        DiameterClientHandler clientHandler = new DiameterClientHandler(
                                messageFactory,
                                correlationEngine,
                                idGenerator,
                                state -> {
                                    connectionState.set(state);
                                    if (state == ConnectionState.DISCONNECTED) {
                                        onDisconnect.accept(DiameterConnection.this);
                                    }
                                }
                        );
                        ch.pipeline()
                                .addLast(new IdleStateHandler(0, 30, 0, TimeUnit.SECONDS))
                                .addLast(new DiameterFrameDecoder())
                                .addLast(new DiameterMessageToByteEncoder())
                                .addLast(clientHandler);
                    }
                });

        ChannelFuture future = bootstrap.connect(host, port);
        future.addListener(f -> {
            if (f.isSuccess()) {
                channelRef.set(((ChannelFuture) f).channel());
                log.info("Connected to Diameter peer {}:{}", host, port);
            } else {
                connectionState.set(ConnectionState.DISCONNECTED);
                long delay = Math.min(30_000L, (long) Math.pow(2, attempt) * 1000L);
                log.warn("Failed to connect to Diameter peer, retrying in {}ms", delay, f.cause());
                eventLoopGroup.schedule(() -> connect(attempt + 1), delay, TimeUnit.MILLISECONDS);
            }
        });
    }

    public Mono<DiameterMessage> sendChargeRequest(ChargeRequest request) {
        Channel channel = channelRef.get();
        if (channel == null || !channel.isActive() || connectionState.get() != ConnectionState.ESTABLISHED) {
            return Mono.error(new DiameterUnavailableException("Diameter channel is inactive"));
        }

        long hopByHopId = idGenerator.nextHopByHopId();
        long endToEndId = idGenerator.nextEndToEndId();
        int requestNumber = ccRequestNumber.getAndIncrement();

        DiameterMessage ccr = messageFactory.createCcr(request, hopByHopId, endToEndId, requestNumber);
        Sinks.One<DiameterMessage> sink = correlationEngine.register(hopByHopId);

        channel.writeAndFlush(encoder.encode(ccr));

        return sink.asMono()
                .timeout(timeout)
                .doFinally(signal -> correlationEngine.remove(hopByHopId))
                .onErrorMap(ex -> ex instanceof java.util.concurrent.TimeoutException
                        ? new DiameterTimeoutException("Diameter CCA not received within " + timeout.toMillis() + "ms")
                        : ex);
    }

    public boolean isConnected() {
        return connectionState.get() == ConnectionState.ESTABLISHED;
    }

    public void close() {
        Channel channel = channelRef.get();
        if (channel != null) {
            channel.close();
        }
    }
}