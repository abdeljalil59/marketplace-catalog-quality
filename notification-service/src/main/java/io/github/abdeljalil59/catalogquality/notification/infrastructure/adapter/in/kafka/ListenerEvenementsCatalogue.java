package io.github.abdeljalil59.catalogquality.notification.infrastructure.adapter.in.kafka;

import io.github.abdeljalil59.catalogquality.notification.application.port.in.RecevoirEvenementCatalogue;
import org.springframework.kafka.annotation.KafkaListener;

public class ListenerEvenementsCatalogue {

    private final TraducteurEvenementCatalogue traducteur;
    private final RecevoirEvenementCatalogue recevoirEvenement;

    public ListenerEvenementsCatalogue(
            TraducteurEvenementCatalogue traducteur, RecevoirEvenementCatalogue recevoirEvenement) {
        this.traducteur = traducteur;
        this.recevoirEvenement = recevoirEvenement;
    }

    @KafkaListener(
            topics = "${notification.kafka.topic}",
            groupId = "${notification.kafka.group-id}")
    public void recevoir(String message) {
        recevoirEvenement.recevoir(traducteur.traduire(message));
    }
}