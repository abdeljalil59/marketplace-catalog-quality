package io.github.abdeljalil59.catalogquality.reporting.infrastructure.adapter.out.kafka;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import org.apache.kafka.clients.admin.Admin;
import org.apache.kafka.clients.admin.AdminClientConfig;
import org.apache.kafka.clients.admin.NewTopic;
import org.apache.kafka.clients.producer.KafkaProducer;
import org.apache.kafka.clients.producer.ProducerConfig;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.apache.kafka.common.serialization.StringSerializer;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.kafka.KafkaContainer;

@Testcontainers
class SurveillanceDltKafkaTest {

    @Container
    static final KafkaContainer KAFKA = new KafkaContainer("apache/kafka:4.0.0");

    private String topicMorts;
    private RejeuDeLaDltKafka rejeu;
    private SurveillanceDltKafka surveillance;

    @BeforeEach
    void demarrer() throws Exception {
        String suffixe = UUID.randomUUID().toString().substring(0, 8);
        String topic = "catalog.modeles.v1." + suffixe;
        topicMorts = topic + ".DLT";
        String groupe = "rejeu-" + suffixe;
        creerLesTopics(topic, topicMorts);
        rejeu = new RejeuDeLaDltKafka(KAFKA.getBootstrapServers(), topic, groupe);
        surveillance = new SurveillanceDltKafka(KAFKA.getBootstrapServers(), topic, groupe);
    }

    @Test
    void aucunMessageEnAttenteQuandLaDltEstVide() {
        assertEquals(0L, surveillance.messagesEnAttente());
    }

    @Test
    void compteLesMessagesMortsPasEncoreRejoues() throws Exception {
        publier("cle-1", "message-1");
        publier("cle-2", "message-2");

        assertEquals(2L, surveillance.messagesEnAttente());
    }

    @Test
    void plusAucunMessageEnAttenteApresUnRejeuComplet() throws Exception {
        publier("cle-1", "message-1");
        publier("cle-2", "message-2");
        rejeu.rejouer();

        assertEquals(0L, surveillance.messagesEnAttente());
    }

    @Test
    void necompteQueLesNouveauxMessagesApresUnRejeu() throws Exception {
        publier("cle-1", "message-1");
        publier("cle-2", "message-2");
        rejeu.rejouer();
        publier("cle-3", "message-3");

        assertEquals(1L, surveillance.messagesEnAttente());
    }

    @Test
    void consulterNeModifiePasLaPositionEtLeRejeuRejoueToutEnsuite() throws Exception {
        publier("cle-1", "message-1");
        publier("cle-2", "message-2");

        long premiere = surveillance.messagesEnAttente();
        long seconde = surveillance.messagesEnAttente();
        int rejoues = rejeu.rejouer();

        assertEquals(2L, premiere);
        assertEquals(2L, seconde);
        assertEquals(2, rejoues);
    }

    // ---------- outils du test ----------

    private static void creerLesTopics(String... noms) throws Exception {
        Map<String, Object> config = Map.of(
                AdminClientConfig.BOOTSTRAP_SERVERS_CONFIG, KAFKA.getBootstrapServers());
        try (Admin admin = Admin.create(config)) {
            List<NewTopic> topics = Arrays.stream(noms)
                    .map(nom -> new NewTopic(nom, 1, (short) 1)).toList();
            admin.createTopics(topics).all().get(30, TimeUnit.SECONDS);
        }
    }

    private void publier(String cle, String valeur) throws Exception {
        Map<String, Object> config = Map.of(
                ProducerConfig.BOOTSTRAP_SERVERS_CONFIG, KAFKA.getBootstrapServers(),
                ProducerConfig.KEY_SERIALIZER_CLASS_CONFIG, StringSerializer.class.getName(),
                ProducerConfig.VALUE_SERIALIZER_CLASS_CONFIG, StringSerializer.class.getName());
        try (KafkaProducer<String, String> producteur = new KafkaProducer<>(config)) {
            producteur.send(new ProducerRecord<>(topicMorts, cle, valeur)).get(10, TimeUnit.SECONDS);
        }
    }
}