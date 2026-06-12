package com.telecom.bridge.simulator;

import com.telecom.bridge.infrastructure.diameter.codec.DiameterFrameDecoder;
import com.telecom.bridge.infrastructure.diameter.codec.DiameterMessageToByteEncoder;
import io.netty.bootstrap.ServerBootstrap;
import io.netty.buffer.PooledByteBufAllocator;
import io.netty.channel.Channel;
import io.netty.channel.ChannelFuture;
import io.netty.channel.ChannelInitializer;
import io.netty.channel.ChannelOption;
import io.netty.channel.EventLoopGroup;
import io.netty.channel.nio.NioEventLoopGroup;
import io.netty.channel.socket.SocketChannel;
import io.netty.channel.socket.nio.NioServerSocketChannel;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class DiameterSimulatorServer implements AutoCloseable {

    private static final Logger log = LoggerFactory.getLogger(DiameterSimulatorServer.class);

    private final int port;
    private final long responseDelayMs;
    private final EventLoopGroup bossGroup = new NioEventLoopGroup(1);
    private final EventLoopGroup workerGroup = new NioEventLoopGroup();
    private Channel serverChannel;

    public DiameterSimulatorServer(int port, long responseDelayMs) {
        this.port = port;
        this.responseDelayMs = responseDelayMs;
    }

    public void start() throws InterruptedException {
        ServerBootstrap bootstrap = new ServerBootstrap()
                .group(bossGroup, workerGroup)
                .channel(NioServerSocketChannel.class)
                .childOption(ChannelOption.ALLOCATOR, PooledByteBufAllocator.DEFAULT)
                .childOption(ChannelOption.TCP_NODELAY, true)
                .childHandler(new ChannelInitializer<SocketChannel>() {
                    @Override
                    protected void initChannel(SocketChannel ch) {
                        ch.pipeline()
                                .addLast(new DiameterFrameDecoder())
                                .addLast(new DiameterMessageToByteEncoder())
                                .addLast(new DiameterSimulatorHandler(responseDelayMs));
                    }
                });

        ChannelFuture future = bootstrap.bind("0.0.0.0", port).sync();
        serverChannel = future.channel();
        log.info("Diameter simulator listening on port {}", port);
    }

    public int getPort() {
        return port;
    }

    @Override
    public void close() {
        if (serverChannel != null) {
            serverChannel.close();
        }
        bossGroup.shutdownGracefully();
        workerGroup.shutdownGracefully();
    }
}
