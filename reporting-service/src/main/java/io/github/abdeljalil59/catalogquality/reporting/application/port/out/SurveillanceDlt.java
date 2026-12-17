package io.github.abdeljalil59.catalogquality.reporting.application.port.out;

public interface SurveillanceDlt {

    /**
     * Compte les messages de la file des messages morts qui n'ont pas encore été rejoués.
     * Cette lecture ne modifie rien.
     */
    long messagesEnAttente();
}