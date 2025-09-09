package com.bspd.multisocket.sincera.app;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableAsync;

@SpringBootApplication
@EnableAsync(proxyTargetClass = true)
public class MultiSocketApi {

    public static void main(String[] args) {
        SpringApplication.run(MultiSocketApi.class, args);
    }

}
