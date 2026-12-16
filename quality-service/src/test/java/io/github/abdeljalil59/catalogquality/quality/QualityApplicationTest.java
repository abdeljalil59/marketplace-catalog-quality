package io.github.abdeljalil59.catalogquality.quality;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import java.util.function.BooleanSupplier;
import org.apache.kafka.clients.admin.Admin;
import org.apache.kafka.clients.admin.AdminClientConfig;
import org.apache.kafka.clients.admin.NewTopic;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.clients.consumer.KafkaConsumer;
import org.apache.kafka.clients.consumer.OffsetAndMetadata;
import org.apache.kafka.clients.producer.KafkaProducer;
import org.apache.kafka.clients.producer.ProducerConfig;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.apache.kafka.common.TopicPartition;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.apache.kafka.common.serialization.StringSerializer;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.boot.SpringApplication;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.jdbc.core.JdbcTemplate;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.kafka.KafkaContainer;
import org.testcontainers.postgresql.PostgreSQLContainer;

@Testcontainers
class QualityApplicationTest {

    @Container
    static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:17");

    @Container
    static final KafkaContainer KAFKA = new KafkaContainer("apache/kafka:4.0.0");

    private static String topic;
    private static String topicMorts;
    private static String groupe;
    private static ConfigurableApplicationContext application;

    @BeforeAll
    static void demarrerLApplication() throws Exception {
        String suffixe = UUID.randomUUID().toString().substring(0, 8);
        topic = "catalog.modeles.v1." + suffixe;
        topicMorts = topic + ".DLT";
        groupe = "quality-e2e-" + suffixe;
        creerLesTopics(topic, topicMorts);

        application = SpringApplication.run(QualityApplication.class,
                "--spring.datasource.url=" + POSTGRES.getJdbcUrl(),
                "--spring.datasource.username=" + POSTGRES.getUsername(),
                "--spring.datasource.password=" + POSTGRES.getPassword(),
                "--quality.kafka.bootstrap-servers=" + KAFKA.getBootstrapServers(),
                "--quality.kafka.topic=" + topic,
                "--quality.kafka.group-id=" + groupe);
    }

    @AfterAll
    static void arreterLApplication() {
        if (application != null) {
            application.close();
        }
    }

    @Test
    void lApplicationDemarreEtApplique_lesMigrations() {
        JdbcTemplate jdbc = application.getBean(JdbcTemplate.class);

        Integer migrations = jdbc.queryForObject(
                "SELECT count(*) FROM flyway_schema_history WHERE success", Integer.class);

        assertTrue(migrations >= 1);
    }

    @Test
    void unEvenementDuCatalogueEstConsomme_sansFinirDansLaDlt() throws Exception {
        String modeleId = UUID.randomUUID().toString();

        publier(modeleId, modeleSoumis(UUID.randomUUID().toString(), modeleId));

        attendre(() -> offsetValide() >= 1, Duration.ofSeconds(30));
        assertEquals(List.of(), lireLaDlt(Duration.ofSeconds(3)));
    }

    // ---------- outils du test ----------

    private static String modeleSoumis(String evenementId, String modeleId) {
        return "{\"eventId\":\"" + evenementId + "\",\"type\":\"ModeleSoumis\",\"version\":1,"
                + "\"aggregateId\":\"" + modeleId + "\",\"occurredAt\":\"2026-12-15T10:00:00Z\","
                + "\"data\":{\"nom\":\"Perceuse XR\",\"categorie\":\"Outillage\",\"vendeur\":\"vendeur-1\","
                + "\"attributs\":{\"marque\":\"Bosch\"},\"axes\":[\"couleur\"]}}";
    }

    private static void creerLesTopics(String... noms) throws Exception {
        Map<String, Object> config = Map.of(
                AdminClientConfig.BOOTSTRAP_SERVERS_CONFIG, KAFKA.getBootstrapServers());
        try (Admin admin = Admin.create(config)) {
            List<NewTopic> topics = java.util.Arrays.stream(noms)
                    .map(nom -> new NewTopic(nom, 1, (short) 1)).toList();
            admin.createTopics(topics).all().get(30, TimeUnit.SECONDS);
        }
    }

    private static void publier(String cle, String valeur) throws Exception {
        Map<String, Object> config = Map.of(
                ProducerConfig.BOOTSTRAP_SERVERS_CONFIG, KAFKA.getBootstrapServers(),
                ProducerConfig.KEY_SERIALIZER_CLASS_CONFIG, StringSerializer.class.getName(),
                ProducerConfig.VALUE_SERIALIZER_CLASS_CONFIG, StringSerializer.class.getName());
        try (KafkaProducer<String, String> producteur = new KafkaProducer<>(config)) {
            producteur.send(new ProducerRecord<>(topic, cle, valeur)).get(10, TimeUnit.SECONDS);
        }
    }

    /** Jusqu'où le groupe a lu le topic (0 tant que rien n'est validé). */
    private static long offsetValide() {
        Map<String, Object> config = Map.of(
                AdminClientConfig.BOOTSTRAP_SERVERS_CONFIG, KAFKA.getBootstrapServers());
        try (Admin admin = Admin.create(config)) {
            Map<TopicPartition, OffsetAndMetadata> offsets = admin.listConsumerGroupOffsets(groupe)
                    .partitionsToOffsetAndMetadata().get(10, TimeUnit.SECONDS);
            OffsetAndMetadata offset = offsets.get(new TopicPartition(topic, 0));
            return offset == null ? 0 : offset.offset();
        } catch (Exception e) {
            return 0;
        }
    }

    private static List<String> lireLaDlt(Duration duree) {
        Map<String, Object> config = Map.of(
                ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG, KAFKA.getBootstrapServers(),
                ConsumerConfig.GROUP_ID_CONFIG, "lecteur-dlt-" + UUID.randomUUID(),
                ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "earliest",
                ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class.getName(),
                ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class.getName());
        List<String> valeurs = new ArrayList<>();
        try (KafkaConsumer<String, String> lecteur = new KafkaConsumer<>(config)) {
            lecteur.subscribe(List.of(topicMorts));
            long fin = System.nanoTime() + duree.toNanos();
            while (System.nanoTime() < fin) {
                for (ConsumerRecord<String, String> enregistrement : lecteur.poll(Duration.ofMillis(500))) {
                    valeurs.add(enregistrement.value());
                }
            }
        }
        return valeurs;
    }

    private static void attendre(BooleanSupplier condition, Duration delai) throws InterruptedException {
        long fin = System.nanoTime() + delai.toNanos();
        while (!condition.getAsBoolean()) {
            if (System.nanoTime() > fin) {
                throw new AssertionError("Condition non remplie après " + delai);
            }
            Thread.sleep(100);
        }
    }
}