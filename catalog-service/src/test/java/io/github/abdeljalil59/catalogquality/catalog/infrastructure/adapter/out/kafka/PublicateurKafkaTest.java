package io.github.abdeljalil59.catalogquality.catalog.infrastructure.adapter.out.kafka;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import io.github.abdeljalil59.catalogquality.catalog.infrastructure.adapter.out.mongo.OutboxDocument;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.clients.consumer.KafkaConsumer;
import org.apache.kafka.clients.producer.KafkaProducer;
import org.apache.kafka.clients.producer.ProducerConfig;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.apache.kafka.common.serialization.StringSerializer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.kafka.KafkaContainer;
import static org.junit.jupiter.api.Assertions.assertThrows;
import io.github.abdeljalil59.catalogquality.catalog.infrastructure.adapter.out.mongo.EvenementImpubliable;

@Testcontainers
class PublicateurKafkaTest {

    @Container
    static KafkaContainer kafka = new KafkaContainer("apache/kafka:4.0.0");

    private String topic;
    private KafkaProducer<String, String> producer;
    private PublicateurKafka publicateur;

    @BeforeEach
    void preparer() {
        topic = "test-" + UUID.randomUUID();
        producer = new KafkaProducer<>(Map.<String, Object>of(
                ProducerConfig.BOOTSTRAP_SERVERS_CONFIG, kafka.getBootstrapServers(),
                ProducerConfig.KEY_SERIALIZER_CLASS_CONFIG, StringSerializer.class.getName(),
                ProducerConfig.VALUE_SERIALIZER_CLASS_CONFIG, StringSerializer.class.getName(),
                ProducerConfig.ACKS_CONFIG, "all"));
        publicateur = new PublicateurKafka(producer, topic);
    }

    @AfterEach
    void nettoyer() {
        producer.close();
    }

    private static OutboxDocument evenement(String id, String type, int rang) {
        return new OutboxDocument(
                id, type, 1, "modele-42", Instant.parse("2026-12-11T10:00:00Z"),
                Map.of("nom", "Perceuse XR"), "EN_ATTENTE", rang);
    }

    private List<ConsumerRecord<String, String>> lire(int attendus) {
        List<ConsumerRecord<String, String>> messages = new ArrayList<>();
        try (KafkaConsumer<String, String> consommateur = new KafkaConsumer<>(Map.<String, Object>of(
                ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG, kafka.getBootstrapServers(),
                ConsumerConfig.GROUP_ID_CONFIG, "test-" + UUID.randomUUID(),
                ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "earliest",
                ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class.getName(),
                ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class.getName()))) {
            consommateur.subscribe(List.of(topic));
            long limite = System.currentTimeMillis() + 20_000;
            while (messages.size() < attendus && System.currentTimeMillis() < limite) {
                consommateur.poll(Duration.ofMillis(500)).forEach(messages::add);
            }
        }
        return messages;
    }

    @Test
    void publierEnvoieUnMessageAvecLaCleEtLEnveloppe() {
        publicateur.publier(evenement("evt-1", "ModeleSoumis", 0));

        List<ConsumerRecord<String, String>> messages = lire(1);

        assertEquals(1, messages.size());
        assertEquals("modele-42", messages.get(0).key());
        String corps = messages.get(0).value();
        assertTrue(corps.contains("\"eventId\":\"evt-1\""));
        assertTrue(corps.contains("\"type\":\"ModeleSoumis\""));
        assertTrue(corps.contains("\"version\":1"));
        assertTrue(corps.contains("\"aggregateId\":\"modele-42\""));
        assertTrue(corps.contains("\"occurredAt\":\"2026-12-11T10:00:00Z\""));
        assertTrue(corps.contains("\"nom\":\"Perceuse XR\""));
    }

    @Test
    void deuxEvenementsDeMemeCleArriventDansLOrdre() {
        publicateur.publier(evenement("evt-1", "ModeleSoumis", 0));
        publicateur.publier(evenement("evt-2", "VariantAjoute", 1));

        List<ConsumerRecord<String, String>> messages = lire(2);

        assertEquals(2, messages.size());
        assertTrue(messages.get(0).value().contains("\"eventId\":\"evt-1\""));
        assertTrue(messages.get(1).value().contains("\"eventId\":\"evt-2\""));
    }


    @Test
    void unEvenementTropGrosEstDeclareImpubliable() {
        OutboxDocument enorme = new OutboxDocument(
                "evt-gros", "ModeleSoumis", 1, "modele-42", Instant.parse("2026-12-11T10:00:00Z"),
                Map.of("nom", "x".repeat(2_000_000)), "EN_ATTENTE", 0);

        assertThrows(EvenementImpubliable.class, () -> publicateur.publier(enorme));
    }
}