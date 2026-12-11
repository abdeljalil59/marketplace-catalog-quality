package io.github.abdeljalil59.catalogquality.catalog.infrastructure.adapter.out.mongo;

public class EvenementImpubliable extends RuntimeException {

    public EvenementImpubliable(String message) {
        super(message);
    }

    public EvenementImpubliable(String message, Throwable cause) {
        super(message, cause);
    }
}