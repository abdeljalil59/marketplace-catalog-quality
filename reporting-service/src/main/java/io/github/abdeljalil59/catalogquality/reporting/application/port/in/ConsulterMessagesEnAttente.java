package io.github.abdeljalil59.catalogquality.reporting.application.port.in;

public interface ConsulterMessagesEnAttente {

    /**
     * Donne le nombre de messages morts qui attendent d'être rejoués.
     */
    long executer();
}