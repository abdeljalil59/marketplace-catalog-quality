package io.github.abdeljalil59.catalogquality.quality.infrastructure.adapter.in.kafka;

import io.github.abdeljalil59.catalogquality.quality.application.port.in.TraiterEvenementCatalogue;
import org.springframework.kafka.annotation.KafkaListener;

public class ListenerEvenementsCatalogue {

    private final TraducteurEvenementCatalogue traducteur;
    private final TraiterEvenementCatalogue traitement;

    public ListenerEvenementsCatalogue(
            TraducteurEvenementCatalogue traducteur, TraiterEvenementCatalogue traitement) {
        this.traducteur = traducteur;
        this.traitement = traitement;
    }

    @KafkaListener(topics = "${quality.kafka.topic}", groupId = "${quality.kafka.group-id}")
    public void recevoir(String message) {
        traitement.traiter(traducteur.traduire(message));
    }
}