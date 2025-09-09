package com.bspd.multisocket.sincera.app.service;


public interface JsonMessageSenderService {
    void sendMessageAsync(String messgae) throws Exception;
    boolean isSocketConnected();
    void close();
}
