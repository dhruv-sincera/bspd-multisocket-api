package com.bspd.multisocket.sincera.app.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.Map;

@Setter
@Getter
@Component
@ConfigurationProperties(prefix = "uap.socket")
public class SocketServersConfig {

    private Map<String, ServerDetails> servers = new HashMap<>();

    @Setter
    @Getter
    public static class ServerDetails {

        private String host;
        private int port;

    }
}
