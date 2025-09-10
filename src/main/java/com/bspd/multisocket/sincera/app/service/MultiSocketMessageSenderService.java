package com.bspd.multisocket.sincera.app.service;

import com.bspd.multisocket.sincera.app.config.SocketServersConfig;
import com.bspd.multisocket.sincera.app.exception.SocketUnavailableException;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.netty.bootstrap.Bootstrap;
import io.netty.buffer.Unpooled;
import io.netty.channel.*;
import io.netty.channel.nio.NioEventLoopGroup;
import io.netty.channel.socket.nio.NioSocketChannel;
import io.netty.util.CharsetUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.locks.ReentrantLock;

import static com.bspd.multisocket.sincera.app.util.Constants.SOURCE_SYSTEM_FIELD;


@Service
public class MultiSocketMessageSenderService implements JsonMessageSenderService {

    private static final Logger log = LoggerFactory.getLogger(MultiSocketMessageSenderService.class);

    private final SocketServersConfig serversConfig;
    private final ObjectMapper mapper;

    // One channel & loop group per source key
    final Map<String, Channel> channelMap = new ConcurrentHashMap<>();
    final Map<String, EventLoopGroup> groupMap = new ConcurrentHashMap<>();
    private final Map<String, ReentrantLock> connectLocks = new ConcurrentHashMap<>();

    public MultiSocketMessageSenderService(SocketServersConfig serversConfig, ObjectMapper mapper) {
        this.serversConfig = serversConfig;
        this.mapper = mapper;
    }

    private ReentrantLock lockFor(String source) {
        return connectLocks.computeIfAbsent(source, k -> new ReentrantLock());
    }

    private void connectIfNeeded(String source) throws InterruptedException {
        Channel existing = channelMap.get(source);
        if (existing != null && existing.isActive() && existing.isOpen()) return;

        ReentrantLock lock = lockFor(source);
        lock.lock();
        try {
            Channel again = channelMap.get(source);
            if (again != null && again.isActive() && again.isOpen()) return;

            SocketServersConfig.ServerDetails server = serversConfig.getServers().get(source);
            if (server == null) {
                throw new IllegalArgumentException("Unknown source for socket routing: " + source);
            }

            EventLoopGroup group = new NioEventLoopGroup();
            Bootstrap bootstrap = new Bootstrap();
            bootstrap.group(group)
                    .channel(NioSocketChannel.class)
                    .option(ChannelOption.SO_KEEPALIVE, true)
                    .handler(new ChannelInitializer<NioSocketChannel>() {
                        @Override
                        protected void initChannel(NioSocketChannel ch) {
                            ch.pipeline().addLast(new SimpleChannelInboundHandler<Object>() {
                                @Override
                                protected void channelRead0(ChannelHandlerContext ctx, Object msg) {}
                            });
                        }
                    });

            ChannelFuture future = bootstrap.connect(server.getHost(), server.getPort()).sync();
            if (future.isSuccess()) {
                channelMap.put(source, future.channel());
                groupMap.put(source, group);
                log.info("Connected Netty for source={} at {}:{}", source, server.getHost(), server.getPort());
            } else {
                throw new SocketUnavailableException("Connect failed for source=" + source);
            }
        } finally {
            lock.unlock();
        }
    }

    @Override
    public boolean isSocketConnected() {
        return channelMap.values().stream().anyMatch(ch -> ch.isOpen() && ch.isActive());
    }

    @Async("socketSenderExecutor")
    @Override
    public void sendMessageAsync(String message) throws JsonProcessingException {

        JsonNode node = mapper.readTree(message);
        String source = node.path(SOURCE_SYSTEM_FIELD).asText(null);

        if(source != null){
            source = source.toLowerCase();
        }

        try {
            connectIfNeeded(source);

            Channel ch = channelMap.get(source);

            // Concurrent sends: Netty handles IO; our @Async ensures we don't block caller threads.
            String finalSource = source;
            ch.writeAndFlush(Unpooled.copiedBuffer(node+ "\n", CharsetUtil.UTF_8))
                    .addListener((ChannelFutureListener) future -> {
                        if (!future.isSuccess()) {
                            log.error("Send failed for source={}, cause={}, \nmessage={}", finalSource, future.cause().toString(), node);
                        }
                        else {
                            log.info("Message pushed successfully : \n {} ", node);
                        }
                    });

        } catch (Exception e) {
            log.error("Exception while sending for source={}, \nerr={}, \nmessage={}", source, e.toString(), node);
        }
    }

    @Override
    public synchronized void close() {
        channelMap.forEach((source, ch) -> {
            try {
                if (ch != null) ch.close().sync();
                EventLoopGroup group = groupMap.get(source);
                if (group != null) group.shutdownGracefully();
                log.info("Closed Netty for source={}", source);
            } catch (InterruptedException ie) {
                Thread.currentThread().interrupt();
                log.error("Interrupted closing for source={}", source, ie);
            } catch (Exception ex) {
                log.error("Error closing for source={}", source, ex);
            }
        });
    }
}
