package io.github.abdeljalil59.catalogquality.notification.infrastructure.adapter.in.kafka;

import static org.junit.jupiter.api.Assertions.assertEquals;

import io.github.abdeljalil59.catalogquality.notification.application.port.in.EvenementCatalogue;
import io.github.abdeljalil59.catalogquality.notification.application.port.in.ModeleSoumisRecu;
import io.github.abdeljalil59.catalogquality.notification.application.port.in.RecevoirEvenementCatalogue;
import io.github.abdeljalil59.catalogquality.notification.application.port.in.VariantAjouteRecu;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.BooleanSupplier;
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

@Testcontainers
class ListenerEvenementsCatalogueKafkaTest {

    private static final String MODELE_SOUMIS = """
            {"eventId":"evt-1","type":"ModeleSoumis","version":1,"aggregateId":"modele-1",\
            "occurredAt":"2026-12-15T10:00:00Z",\
            "data":{"nom":"Perceuse XR","categorie":"Outillage","vendeur":"vendeur-1",\
            "attributs":{"marque":"Bosch"},"axes":["couleur"]}}""";

    private static final String VARIANT_AJOUTE = """
            {"eventId":"evt-2","type":"VariantAjoute","version":1,"aggregateId":"modele-1",\
            "occurredAt":"2026-12-15T10:01:00Z","data":{"valeurs":{"couleur":"rouge"}}}""";

    @Container
    static final KafkaContainer KAFKA = new KafkaContainer("apache/kafka:4.0.0");

    private String topic;
    private String topicMorts;
    private Recepteur recepteur;
    private AnnotationConfigApplicationContext contexte;

    @BeforeEach
    void demarrer() throws Exception {
        String suffixe = UUID.randomUUID().toString().substring(0, 8);
        topic = "catalog.modeles.v1." + suffixe;
        topicMorts = topic + ".DLT";
        creerLesTopics();

        recepteur = new Recepteur();
        contexte = new AnnotationConfigApplicationContext();
        contexte.getEnvironment().getPropertySources().addFirst(new MapPropertySource("test", Map.of(
                "notification.kafka.bootstrap-servers", KAFKA.getBootstrapServers(),
                "notification.kafka.topic", topic,
                "notification.kafka.group-id", "notification-test-" + suffixe)));
        contexte.registerBean("recepteur", RecevoirEvenementCatalogue.class, () -> recepteur);
        contexte.registerBean(TraducteurEvenementCatalogue.class);
        contexte.registerBean(ListenerEvenementsCatalogue.class);
        contexte.register(ConfigurationConsommateurKafka.class);
        contexte.refresh();
    }

    @AfterEach
    void arreter() {
        contexte.close();
    }

    @Test
    void unModeleSoumisArriveJusquAuCasDUsage() throws Exception {
        publier("modele-1", MODELE_SOUMIS);

        attendre(() -> recepteur.recus.size() == 1, Duration.ofSeconds(30));

        assertEquals(
                List.of(new ModeleSoumisRecu("evt-1", "modele-1", "vendeur-1", MODELE_SOUMIS)),
                recepteur.recus);
    }

    @Test
    void unVariantAjouteArriveJusquAuCasDUsage() throws Exception {
        publier("modele-1", VARIANT_AJOUTE);

        attendre(() -> recepteur.recus.size() == 1, Duration.ofSeconds(30));

        assertEquals(
                List.of(new VariantAjouteRecu("evt-2", "modele-1", VARIANT_AJOUTE)),
                recepteur.recus);
    }

    @Test
    void unMessageIllisibleVaDansLaDlt_etLeMessageSuivantPasseQuandMeme() throws Exception {
        publier("cle", "{pas du json");
        publier("modele-1", VARIANT_AJOUTE);

        attendre(() -> recepteur.recus.size() == 1, Duration.ofSeconds(30));

        assertEquals(List.of("{pas du json"), lireLaDlt(1, Duration.ofSeconds(30)));
        assertEquals(1, recepteur.appels.get());
    }

    @Test
    void unEchecPassagerEstRetente() throws Exception {
        recepteur.echecsAvantSucces = 1;

        publier("modele-1", MODELE_SOUMIS);

        attendre(() -> recepteur.recus.size() == 1, Duration.ofSeconds(30));
        assertEquals(2, recepteur.appels.get());
    }

    @Test
    void unEchecPersistantFinitDansLaDlt_apresQuatreEssais() throws Exception {
        recepteur.echecsAvantSucces = Integer.MAX_VALUE;

        publier("modele-1", MODELE_SOUMIS);

        assertEquals(List.of(MODELE_SOUMIS), lireLaDlt(1, Duration.ofSeconds(60)));
        assertEquals(4, recepteur.appels.get());
        assertEquals(0, recepteur.recus.size());
    }

    // ---------- outils du test ----------

    private void creerLesTopics() throws Exception {
        Map<String, Object> config = Map.of(
                AdminClientConfig.BOOTSTRAP_SERVERS_CONFIG, KAFKA.getBootstrapServers());
        try (Admin admin = Admin.create(config)) {
            admin.createTopics(List.of(
                            new NewTopic(topic, 1, (short) 1),
                            new NewTopic(topicMorts, 1, (short) 1)))
                    .all()
                    .get(30, TimeUnit.SECONDS);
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

    private List<String> lireLaDlt(int attendus, Duration delai) {
        Map<String, Object> config = Map.of(
                ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG, KAFKA.getBootstrapServers(),
                ConsumerConfig.GROUP_ID_CONFIG, "lecteur-dlt-" + UUID.randomUUID(),
                ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "earliest",
                ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class.getName(),
                ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class.getName());
        List<String> valeurs = new ArrayList<>();
        try (KafkaConsumer<String, String> lecteur = new KafkaConsumer<>(config)) {
            lecteur.subscribe(List.of(topicMorts));
            long fin = System.nanoTime() + delai.toNanos();
            while (valeurs.size() < attendus && System.nanoTime() < fin) {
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

    static class Recepteur implements RecevoirEvenementCatalogue {
        final List<EvenementCatalogue> recus = new CopyOnWriteArrayList<>();
        final AtomicInteger appels = new AtomicInteger();
        volatile int echecsAvantSucces = 0;

        @Override
        public void recevoir(EvenementCatalogue evenement) {
            if (appels.incrementAndGet() <= echecsAvantSucces) {
                throw new IllegalStateException("panne simulée");
            }
            recus.add(evenement);
        }
    }
}