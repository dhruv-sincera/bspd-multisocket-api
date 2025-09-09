package com.bspd.multisocket.sincera.app.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Setter
@Getter
@Component
@ConfigurationProperties(prefix = "socket.sender.pool")
public class SocketPoolProps {
    private int core;
    private int max;
    private int queue;
    private int keepAliveSec;

}