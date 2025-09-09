package com.bspd.multisocket.sincera.app.service;

import com.bspd.multisocket.sincera.app.config.SocketServersConfig;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import io.netty.channel.*;
import io.netty.channel.nio.NioEventLoopGroup;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class MultiSocketMessageSenderServiceTest {

    private SocketServersConfig serversConfig;
    private ObjectMapper mapper;
    private MultiSocketMessageSenderService service;

    @BeforeEach
    void setUp() {
        serversConfig = mock(SocketServersConfig.class);
        mapper = new ObjectMapper();
        service = new MultiSocketMessageSenderService(serversConfig, mapper);
    }

    @Test
    void testIsSocketConnected_NoChannels() {
        assertFalse(service.isSocketConnected());
    }

    @Test
    void testSendMessageAsync_WithValidSource() throws Exception {
        // mock server config
        SocketServersConfig.ServerDetails details = mock(SocketServersConfig.ServerDetails.class);
        when(details.getHost()).thenReturn("localhost");
        when(details.getPort()).thenReturn(1234);
        Map<String, SocketServersConfig.ServerDetails> servers = new HashMap<>();
        servers.put("test", details);
        when(serversConfig.getServers()).thenReturn(servers);

        // mock channel and future
        Channel mockChannel = mock(Channel.class);
        when(mockChannel.isActive()).thenReturn(true);
        when(mockChannel.isOpen()).thenReturn(true);
        when(mockChannel.writeAndFlush(any())).thenReturn(mock(ChannelFuture.class));

        // preload channelMap so connectIfNeeded skips bootstrap
        service.channelMap.put("test", mockChannel);

        ObjectNode node = mapper.createObjectNode();
        node.put("1data-source-system", "test");

        service.sendMessageAsync(node.toString());

        verify(mockChannel, atLeastOnce()).writeAndFlush(any());
    }

    @Test
    void testSendMessageAsync_WithInvalidSource() throws Exception {
        ObjectNode node = mapper.createObjectNode();
        node.put("1data-source-system", "unknown");

        // no server mapping
        when(serversConfig.getServers()).thenReturn(new HashMap<>());

        service.sendMessageAsync(node.toString());
        // nothing thrown → handled internally
    }

    @Test
    void testClose_ShutsDownChannels() throws Exception {
        Channel mockChannel = mock(Channel.class);
        when(mockChannel.close()).thenReturn(mock(ChannelFuture.class));
        when(mockChannel.isOpen()).thenReturn(true);
        when(mockChannel.isActive()).thenReturn(true);

        EventLoopGroup mockGroup = mock(NioEventLoopGroup.class);

        service.channelMap.put("test", mockChannel);
        service.groupMap.put("test", mockGroup);

        service.close();

        verify(mockChannel, times(1)).close();
        verify(mockGroup, times(1)).shutdownGracefully();
    }
}

