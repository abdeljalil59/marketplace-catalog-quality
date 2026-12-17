package io.github.abdeljalil59.catalogquality.reporting.application;

import io.github.abdeljalil59.catalogquality.reporting.application.port.in.ConsulterMessagesEnAttente;
import io.github.abdeljalil59.catalogquality.reporting.application.port.out.SurveillanceDlt;

public class ConsulterMessagesEnAttenteHandler implements ConsulterMessagesEnAttente {

    private final SurveillanceDlt surveillance;

    public ConsulterMessagesEnAttenteHandler(SurveillanceDlt surveillance) {
        this.surveillance = surveillance;
    }

    @Override
    public long executer() {
        return surveillance.messagesEnAttente();
    }
}