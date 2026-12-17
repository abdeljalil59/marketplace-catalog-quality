package io.github.abdeljalil59.catalogquality.reporting.application.port.in;

public interface RejouerMessagesEnEchec {

    /**
     * Rejoue les messages de la file des messages morts et renvoie leur nombre.
     */
    int executer();
}