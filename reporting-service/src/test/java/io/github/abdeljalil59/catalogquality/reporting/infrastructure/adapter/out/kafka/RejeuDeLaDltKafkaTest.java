package io.github.abdeljalil59.catalogquality.reporting.infrastructure.adapter.out.kafka;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.time.Duration;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import org.apache.kafka.clients.admin.Admin;
import org.apache.kafka.clients.admin.AdminClientConfig;
import org.apache.kafka.clients.admin.NewTopic;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.clients.consumer.KafkaConsumer;
import org.apache.kafka.clients.producer.KafkaProducer;
import org.apache.kafka.clients.producer.ProducerConfig;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.apache.kafka.common.serialization.StringSerializer;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.kafka.KafkaContainer;

@Testcontainers
class RejeuDeLaDltKafkaTest {

    @Container
    static final KafkaContainer KAFKA = new KafkaContainer("apache/kafka:4.0.0");

    private String topic;
    private String topicMorts;
    private RejeuDeLaDltKafka rejeu;

    @BeforeEach
    void demarrer() throws Exception {
        String suffixe = UUID.randomUUID().toString().substring(0, 8);
        topic = "catalog.modeles.v1." + suffixe;
        topicMorts = topic + ".DLT";
        creerLesTopics(topic, topicMorts);
        rejeu = new RejeuDeLaDltKafka(KAFKA.getBootstrapServers(), topic, "rejeu-" + suffixe);
    }

    @Test
    void rejoueLesMessagesMortsDansLeTopicDOrigineAvecLeurCle() throws Exception {
        publier(topicMorts, "cle-1", "message-1");
        publier(topicMorts, "cle-2", "message-2");

        int rejoues = rejeu.rejouer();

        assertEquals(2, rejoues);
        assertEquals(List.of("cle-1=message-1", "cle-2=message-2"), lire(topic));
    }

    @Test
    void neFaitRienQuandLaDltEstVide() {
        int rejoues = rejeu.rejouer();

        assertEquals(0, rejoues);
        assertEquals(List.of(), lire(topic));
    }

    @Test
    void unSecondRejeuNeRejouePasCeQuiAEteRejoue() throws Exception {
        publier(topicMorts, "cle-1", "message-1");
        publier(topicMorts, "cle-2", "message-2");

        int premier = rejeu.rejouer();
        int second = rejeu.rejouer();

        assertEquals(2, premier);
        assertEquals(0, second);
        assertEquals(List.of("cle-1=message-1", "cle-2=message-2"), lire(topic));
    }

    @Test
    void neRejoueQueLesNouveauxMessagesMorts() throws Exception {
        publier(topicMorts, "cle-1", "message-1");
        publier(topicMorts, "cle-2", "message-2");
        rejeu.rejouer();
        publier(topicMorts, "cle-3", "message-3");

        int rejoues = rejeu.rejouer();

        assertEquals(1, rejoues);
        assertEquals(
                List.of("cle-1=message-1", "cle-2=message-2", "cle-3=message-3"), lire(topic));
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

    private static void publier(String topicCible, String cle, String valeur) throws Exception {
        Map<String, Object> config = Map.of(
                ProducerConfig.BOOTSTRAP_SERVERS_CONFIG, KAFKA.getBootstrapServers(),
                ProducerConfig.KEY_SERIALIZER_CLASS_CONFIG, StringSerializer.class.getName(),
                ProducerConfig.VALUE_SERIALIZER_CLASS_CONFIG, StringSerializer.class.getName());
        try (KafkaProducer<String, String> producteur = new KafkaProducer<>(config)) {
            producteur.send(new ProducerRecord<>(topicCible, cle, valeur)).get(10, TimeUnit.SECONDS);
        }
    }

    private static List<String> lire(String topicLu) {
        Map<String, Object> config = Map.of(
                ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG, KAFKA.getBootstrapServers(),
                ConsumerConfig.GROUP_ID_CONFIG, "lecteur-" + UUID.randomUUID(),
                ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "earliest",
                ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class.getName(),
                ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class.getName());
        List<String> lus = new ArrayList<>();
        try (KafkaConsumer<String, String> lecteur = new KafkaConsumer<>(config)) {
            lecteur.subscribe(List.of(topicLu));
            long fin = System.nanoTime() + Duration.ofSeconds(4).toNanos();
            while (System.nanoTime() < fin) {
                for (ConsumerRecord<String, String> enregistrement : lecteur.poll(Duration.ofMillis(500))) {
                    lus.add(enregistrement.key() + "=" + enregistrement.value());
                }
            }
        }
        return lus;
    }
}