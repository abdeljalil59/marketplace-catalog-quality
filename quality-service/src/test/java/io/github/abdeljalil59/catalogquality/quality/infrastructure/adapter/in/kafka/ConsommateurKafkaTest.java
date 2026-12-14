package io.github.abdeljalil59.catalogquality.quality.infrastructure.adapter.in.kafka;

import static org.junit.jupiter.api.Assertions.assertEquals;

import io.github.abdeljalil59.catalogquality.quality.application.port.in.TraiterEvenementCatalogue;
import io.github.abdeljalil59.catalogquality.quality.application.usecase.TraiterEvenementCatalogueHandler;
import io.github.abdeljalil59.catalogquality.quality.domain.EvaluationQualite;
import io.github.abdeljalil59.catalogquality.quality.infrastructure.adapter.out.postgres.EvaluationRepositoryPostgres;
import io.github.abdeljalil59.catalogquality.quality.infrastructure.adapter.out.postgres.EvenementsTraitesPostgres;
import io.github.abdeljalil59.catalogquality.quality.infrastructure.config.ConfigurationConsommateurKafka;
import io.github.abdeljalil59.catalogquality.quality.infrastructure.config.TraiterEvenementCatalogueTransactionnel;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.BooleanSupplier;
import javax.sql.DataSource;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.consumer.ConsumerRecords;
import org.apache.kafka.clients.consumer.KafkaConsumer;
import org.apache.kafka.clients.producer.KafkaProducer;
import org.apache.kafka.clients.producer.ProducerConfig;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.apache.kafka.common.serialization.StringSerializer;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.core.env.MapPropertySource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.kafka.KafkaContainer;
import org.testcontainers.postgresql.PostgreSQLContainer;

@Testcontainers
class ConsommateurKafkaTest {

    @Container
    static KafkaContainer kafka = new KafkaContainer("apache/kafka:4.0.0");

    @Container
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:17");

    private AnnotationConfigApplicationContext contexte;
    private KafkaProducer<String, String> producteur;
    private EvaluationRepositoryPostgres evaluations;
    private EvenementsTraitesPostgres traites;
    private String topic;
    private UUID modeleId;

    @BeforeEach
    void preparer() {
        topic = "test-" + UUID.randomUUID();
        modeleId = UUID.randomUUID();

        DataSource dataSource = new DriverManagerDataSource(
                postgres.getJdbcUrl(), postgres.getUsername(), postgres.getPassword());
        Flyway.configure().dataSource(dataSource).load().migrate();
        JdbcTemplate jdbc = new JdbcTemplate(dataSource);
        jdbc.update("DELETE FROM evaluation");
        jdbc.update("DELETE FROM evenement_traite");
        evaluations = new EvaluationRepositoryPostgres(jdbc);
        traites = new EvenementsTraitesPostgres(jdbc);
        TraiterEvenementCatalogue traitement = new TraiterEvenementCatalogueTransactionnel(
                new TraiterEvenementCatalogueHandler(evaluations, traites),
                new DataSourceTransactionManager(dataSource));

        contexte = new AnnotationConfigApplicationContext();
        contexte.getEnvironment().getPropertySources().addFirst(new MapPropertySource("test",
                Map.<String, Object>of(
                        "quality.kafka.bootstrap-servers", kafka.getBootstrapServers(),
                        "quality.kafka.topic", topic,
                        "quality.kafka.group-id", "quality-" + UUID.randomUUID())));
        contexte.registerBean(TraiterEvenementCatalogue.class, () -> traitement);
        contexte.registerBean(TraducteurEvenementCatalogue.class);
        contexte.register(ConfigurationConsommateurKafka.class);
        contexte.registerBean(ListenerEvenementsCatalogue.class);
        contexte.refresh();

        producteur = new KafkaProducer<>(Map.<String, Object>of(
                ProducerConfig.BOOTSTRAP_SERVERS_CONFIG, kafka.getBootstrapServers(),
                ProducerConfig.KEY_SERIALIZER_CLASS_CONFIG, StringSerializer.class.getName(),
                ProducerConfig.VALUE_SERIALIZER_CLASS_CONFIG, StringSerializer.class.getName(),
                ProducerConfig.ACKS_CONFIG, "all"));
    }

    @AfterEach
    void nettoyer() {
        producteur.close();
        contexte.close();
    }

    private String soumis(String eventId) {
        return """
                {"eventId":"%s","type":"ModeleSoumis","version":1,"aggregateId":"%s",
                 "data":{"nom":"Perceuse XR","attributs":{"marque":"Bosch"}}}
                """.formatted(eventId, modeleId);
    }

    private String variant(String eventId) {
        return """
                {"eventId":"%s","type":"VariantAjoute","version":1,"aggregateId":"%s",
                 "data":{"valeurs":{"puissance":"18 V"}}}
                """.formatted(eventId, modeleId);
    }

    private void envoyer(String valeur) throws Exception {
        producteur.send(new ProducerRecord<>(topic, modeleId.toString(), valeur)).get();
    }

    private int nombreDeVariants() {
        return evaluations.trouverParModeleId(modeleId)
                .map(EvaluationQualite::nombreDeVariants).orElse(-1);
    }

    private static void attendre(BooleanSupplier condition) throws InterruptedException {
        long limite = System.currentTimeMillis() + 30_000;
        while (!condition.getAsBoolean()) {
            if (System.currentTimeMillis() > limite) {
                throw new AssertionError("Condition non atteinte en 30 secondes");
            }
            Thread.sleep(200);
        }
    }

    private String lireLaDlt() {
        try (KafkaConsumer<String, String> consommateur = new KafkaConsumer<>(Map.<String, Object>of(
                ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG, kafka.getBootstrapServers(),
                ConsumerConfig.GROUP_ID_CONFIG, "dlt-" + UUID.randomUUID(),
                ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "earliest",
                ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class.getName(),
                ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class.getName()))) {
            consommateur.subscribe(List.of(topic + ".DLT"));
            long limite = System.currentTimeMillis() + 40_000;
            while (System.currentTimeMillis() < limite) {
                ConsumerRecords<String, String> messages = consommateur.poll(Duration.ofMillis(500));
                if (!messages.isEmpty()) {
                    return messages.iterator().next().value();
                }
            }
        }
        throw new AssertionError("Aucun message dans la DLT en 40 secondes");
    }

    @Test
    void unModeleSoumisPuisUnVariantAjouteSontTraites() throws Exception {
        envoyer(soumis("evt-1"));
        envoyer(variant("evt-2"));

        attendre(() -> traites.dejaTraite("evt-2"));

        assertEquals(1, nombreDeVariants());
    }

    @Test
    void unDoublonEstIgnore() throws Exception {
        envoyer(soumis("evt-1"));
        envoyer(variant("evt-2"));
        envoyer(variant("evt-2"));
        envoyer(variant("evt-3"));

        attendre(() -> traites.dejaTraite("evt-3"));

        assertEquals(2, nombreDeVariants());
    }

    @Test
    void unMessageIllisibleVaDirectementDansLaDltSansBloquerLeSuivant() throws Exception {
        envoyer("ceci n'est pas du json");
        envoyer(soumis("evt-1"));

        assertEquals("ceci n'est pas du json", lireLaDlt());
        attendre(() -> evaluations.trouverParModeleId(modeleId).isPresent());
    }

    @Test
    void unVariantPourUnModeleInconnuVaDansLaDltApresLesNouvellesTentatives() throws Exception {
        String message = variant("evt-9");
        envoyer(message);

        assertEquals(message, lireLaDlt());
    }
}