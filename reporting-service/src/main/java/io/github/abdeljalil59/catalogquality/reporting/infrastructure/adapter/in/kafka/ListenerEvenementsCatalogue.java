package io.github.abdeljalil59.catalogquality.reporting.infrastructure.adapter.in.kafka;

import io.github.abdeljalil59.catalogquality.reporting.application.port.in.EnregistrerEvenementCatalogue;
import org.springframework.kafka.annotation.KafkaListener;

public class ListenerEvenementsCatalogue {

    private final TraducteurEvenementCatalogue traducteur;
    private final EnregistrerEvenementCatalogue enregistrement;

    public ListenerEvenementsCatalogue(
            TraducteurEvenementCatalogue traducteur, EnregistrerEvenementCatalogue enregistrement) {
        this.traducteur = traducteur;
        this.enregistrement = enregistrement;
    }

    @KafkaListener(topics = "${reporting.kafka.topic}", groupId = "${reporting.kafka.group-id}")
    public void recevoir(String message) {
        enregistrement.executer(traducteur.traduire(message));
    }
}