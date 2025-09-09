package com.bspd.multisocket.sincera.app.exception;

public class SocketUnavailableException extends RuntimeException {

    public SocketUnavailableException(String message) {
        super(message);
    }

    public SocketUnavailableException(String message, Throwable cause) {
        super(message, cause);
    }
}
