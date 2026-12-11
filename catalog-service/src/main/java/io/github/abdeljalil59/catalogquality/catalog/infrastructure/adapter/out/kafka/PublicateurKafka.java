package io.github.abdeljalil59.catalogquality.catalog.infrastructure.adapter.out.kafka;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.ExecutionException;

import io.github.abdeljalil59.catalogquality.catalog.infrastructure.adapter.out.mongo.OutboxDocument;
import io.github.abdeljalil59.catalogquality.catalog.infrastructure.adapter.out.mongo.PublicateurMessages;
import org.apache.kafka.clients.producer.Producer;
import org.apache.kafka.clients.producer.ProducerRecord;
import tools.jackson.databind.json.JsonMapper;

public class PublicateurKafka implements PublicateurMessages {

    private static final JsonMapper JSON = JsonMapper.builder().build();

    private final Producer<String, String> producer;
    private final String topic;

    public PublicateurKafka(Producer<String, String> producer, String topic) {
        this.producer = producer;
        this.topic = topic;
    }

    @Override
    public void publier(OutboxDocument evenement) {
        String message = enveloppe(evenement);
        try {
            producer.send(new ProducerRecord<>(topic, evenement.cle(), message)).get();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Publication interrompue : " + evenement.id(), e);
        } catch (ExecutionException e) {
            throw new IllegalStateException("Kafka a refusé l'événement " + evenement.id(), e);
        }
    }

    private static String enveloppe(OutboxDocument evenement) {
        Map<String, Object> enveloppe = new LinkedHashMap<>();
        enveloppe.put("eventId", evenement.id());
        enveloppe.put("type", evenement.type());
        enveloppe.put("version", evenement.version());
        enveloppe.put("aggregateId", evenement.cle());
        enveloppe.put("occurredAt", evenement.occurredAt().toString());
        enveloppe.put("data", evenement.data());
        return JSON.writeValueAsString(enveloppe);
    }

}