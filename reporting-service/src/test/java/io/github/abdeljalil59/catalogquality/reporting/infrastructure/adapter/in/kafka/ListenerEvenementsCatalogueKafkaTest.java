package io.github.abdeljalil59.catalogquality.reporting.infrastructure.adapter.in.kafka;

import io.github.abdeljalil59.catalogquality.reporting.application.port.in.EnregistrerEvenementCatalogue;
import io.github.abdeljalil59.catalogquality.reporting.domain.EvenementCatalogue;
import io.github.abdeljalil59.catalogquality.reporting.domain.EvenementCatalogue.ModeleSoumis;
import io.github.abdeljalil59.catalogquality.reporting.infrastructure.config.ConfigurationConsommateurKafka;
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
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.core.env.MapPropertySource;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.kafka.KafkaContainer;

import java.time.Duration;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.BooleanSupplier;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;

@Testcontainers
class ListenerEvenementsCatalogueKafkaTest {

    @Container
    static final KafkaContainer KAFKA = new KafkaContainer("apache/kafka:4.0.0");

    private String topic;
    private String topicMorts;
    private EnregistreurDeTest enregistreur;
    private AnnotationConfigApplicationContext contexte;

    @BeforeEach
    void demarrer() throws Exception {
        String suffixe = UUID.randomUUID().toString().substring(0, 8);
        topic = "catalog.modeles.v1." + suffixe;
        topicMorts = topic + ".DLT";
        creerLesTopics(topic, topicMorts);

        enregistreur = new EnregistreurDeTest();
        contexte = new AnnotationConfigApplicationContext();
        contexte.getEnvironment().getPropertySources().addFirst(new MapPropertySource("test", Map.<String, Object>of(
                "reporting.kafka.bootstrap-servers", KAFKA.getBootstrapServers(),
                "reporting.kafka.topic", topic,
                "reporting.kafka.group-id", "reporting-test-" + suffixe)));
        contexte.register(ConfigurationConsommateurKafka.class);
        contexte.registerBean(ListenerEvenementsCatalogue.class,
                () -> new ListenerEvenementsCatalogue(new TraducteurEvenementCatalogue(), enregistreur));
        contexte.refresh();
    }

    @AfterEach
    void arreter() {
        if (contexte != null) {
            contexte.close();
        }
    }

    @Test
    void unMessageValideEstTransmisAuCasDUsage() throws Exception {
        String modeleId = UUID.randomUUID().toString();

        publier(modeleId, modeleSoumis("evt-1", modeleId));

        attendre(() -> enregistreur.recus().size() == 1, Duration.ofSeconds(30));
        ModeleSoumis recu = assertInstanceOf(ModeleSoumis.class, enregistreur.recus().get(0));
        assertEquals("evt-1", recu.evenementId());
        assertEquals(UUID.fromString(modeleId), recu.modeleId());
        assertEquals("Outillage", recu.categorie());
        assertEquals(List.of(), lireLaDlt(Duration.ofSeconds(3)));
    }

    @Test
    void deuxEvenementsDuMemeModeleSontRecusDansLOrdre() throws Exception {
        String modeleId = UUID.randomUUID().toString();

        publier(modeleId, modeleSoumis("evt-1", modeleId));
        publier(modeleId, variantAjoute("evt-2", modeleId));

        attendre(() -> enregistreur.recus().size() == 2, Duration.ofSeconds(30));
        assertEquals("evt-1", enregistreur.recus().get(0).evenementId());
        assertEquals("evt-2", enregistreur.recus().get(1).evenementId());
    }

    @Test
    void unMessageIllisibleVaDansLaDltSansEtreRejoue() throws Exception {
        publier("cle", "pas du json");

        List<String> morts = lireLaDlt(Duration.ofSeconds(10));

        assertEquals(List.of("pas du json"), morts);
        assertEquals(0, enregistreur.tentatives());
    }

    @Test
    void uneErreurTemporaireEstRejoueeJusquAuSucces() throws Exception {
        String modeleId = UUID.randomUUID().toString();
        enregistreur.echouerLesProchains(1);

        publier(modeleId, modeleSoumis("evt-1", modeleId));

        attendre(() -> enregistreur.recus().size() == 1, Duration.ofSeconds(30));
        assertEquals(2, enregistreur.tentatives());
        assertEquals(List.of(), lireLaDlt(Duration.ofSeconds(3)));
    }

    @Test
    void uneErreurPersistanteFinitDansLaDltApresTroisReessais() throws Exception {
        String modeleId = UUID.randomUUID().toString();
        String message = modeleSoumis("evt-1", modeleId);
        enregistreur.echouerLesProchains(Integer.MAX_VALUE);

        publier(modeleId, message);

        attendre(() -> enregistreur.tentatives() >= 4, Duration.ofSeconds(40));
        assertEquals(List.of(message), lireLaDlt(Duration.ofSeconds(10)));
        assertEquals(4, enregistreur.tentatives());
        assertEquals(List.of(), enregistreur.recus());
    }

    // ---------- faux cas d'usage ----------

    static class EnregistreurDeTest implements EnregistrerEvenementCatalogue {

        private final List<EvenementCatalogue> recus = new CopyOnWriteArrayList<>();
        private final AtomicInteger tentatives = new AtomicInteger();
        private final AtomicInteger echecsRestants = new AtomicInteger();

        void echouerLesProchains(int nombre) {
            echecsRestants.set(nombre);
        }

        int tentatives() {
            return tentatives.get();
        }

        List<EvenementCatalogue> recus() {
            return recus;
        }

        @Override
        public Enregistrement executer(EvenementCatalogue evenement) {
            tentatives.incrementAndGet();
            if (echecsRestants.getAndUpdate(n -> n > 0 ? n - 1 : 0) > 0) {
                throw new IllegalStateException("panne simulee");
            }
            recus.add(evenement);
            return Enregistrement.NOUVEAU;
        }
    }

    // ---------- outils du test ----------

    private static String modeleSoumis(String evenementId, String modeleId) {
        return "{\"eventId\":\"" + evenementId + "\",\"type\":\"ModeleSoumis\",\"version\":1,"
                + "\"aggregateId\":\"" + modeleId + "\",\"occurredAt\":\"2026-12-17T10:00:00Z\","
                + "\"data\":{\"nom\":\"Perceuse XR\",\"categorie\":\"Outillage\",\"vendeur\":\"vendeur-1\","
                + "\"attributs\":{\"marque\":\"Bosch\"},\"axes\":[\"couleur\"]}}";
    }

    private static String variantAjoute(String evenementId, String modeleId) {
        return "{\"eventId\":\"" + evenementId + "\",\"type\":\"VariantAjoute\",\"version\":1,"
                + "\"aggregateId\":\"" + modeleId + "\",\"occurredAt\":\"2026-12-17T10:05:00Z\","
                + "\"data\":{\"valeurs\":{\"couleur\":\"rouge\"}}}";
    }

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
            producteur.send(new ProducerRecord<>(topic, cle, valeur)).get(10, TimeUnit.SECONDS);
        }
    }

    private List<String> lireLaDlt(Duration duree) {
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
                throw new AssertionError("Condition non remplie apres " + delai);
            }
            Thread.sleep(100);
        }
    }
}