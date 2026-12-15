package io.github.abdeljalil59.catalogquality.notification.infrastructure.adapter.in.kafka;

public class MessageIllisible extends RuntimeException {

    public MessageIllisible(String message) {
        super(message);
    }

    public MessageIllisible(String message, Throwable cause) {
        super(message, cause);
    }
}