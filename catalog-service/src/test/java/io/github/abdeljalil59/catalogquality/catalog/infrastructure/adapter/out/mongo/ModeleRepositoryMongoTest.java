package io.github.abdeljalil59.catalogquality.catalog.infrastructure.adapter.out.mongo;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoClients;
import io.github.abdeljalil59.catalogquality.catalog.domain.Modele;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.index.Index;
import org.springframework.data.mongodb.core.query.Query;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.mongodb.MongoDBContainer;

@Testcontainers
class ModeleRepositoryMongoTest {

    @Container
    static MongoDBContainer mongo = new MongoDBContainer("mongo:8.0").withReplicaSet();

    private MongoClient client;
    private MongoTemplate mongoTemplate;
    private ModeleRepositoryMongo repository;

    @BeforeEach
    void preparer() {
        client = MongoClients.create(mongo.getConnectionString());
        mongoTemplate = new MongoTemplate(client, "catalog_test");
        mongoTemplate.dropCollection(ModeleDocument.class);
        mongoTemplate.dropCollection(OutboxDocument.class);
        mongoTemplate.createCollection(ModeleDocument.class);
        mongoTemplate.createCollection(OutboxDocument.class);
        repository = new ModeleRepositoryMongo(mongoTemplate);
    }

    @AfterEach
    void nettoyer() {
        client.close();
    }

    private static Modele perceuseXr() {
        Modele modele = Modele.soumettre(
                "Perceuse XR", "Outillage", Map.of("marque", "Bosch"),
                "vendeur-1", List.of("puissance", "couleur"));
        modele.ajouterVariant(Map.of("puissance", "18 V", "couleur", "rouge"));
        modele.ajouterVariant(Map.of("puissance", "18 V", "couleur", "bleu"));
        return modele;
    }

    @Test
    void sauvegarderPuisRelireRetrouveLeMemeModele() {
        Modele original = perceuseXr();

        repository.sauvegarder(original);
        Modele relu = repository.trouverParId(original.id()).orElseThrow();

        assertEquals(original.nom(), relu.nom());
        assertEquals(original.categorie(), relu.categorie());
        assertEquals(original.attributs(), relu.attributs());
        assertEquals(original.vendeur(), relu.vendeur());
        assertEquals(original.axes(), relu.axes());
        assertEquals(original.variants(), relu.variants());
        assertTrue(relu.evenementsProduits().isEmpty());
    }

    @Test
    void unIdentifiantInconnuRetourneUnResultatVide() {
        repository.sauvegarder(perceuseXr());

        assertTrue(repository.trouverParId(UUID.randomUUID()).isEmpty());
    }

    @Test
    void ajouterUnVariantPuisResauvegarderNeCreePasUnSecondDocument() {
        Modele modele = perceuseXr();
        repository.sauvegarder(modele);

        Modele relu = repository.trouverParId(modele.id()).orElseThrow();
        relu.ajouterVariant(Map.of("puissance", "36 V", "couleur", "rouge"));
        repository.sauvegarder(relu);

        assertEquals(1L, mongoTemplate.count(new Query(), ModeleDocument.class));
        assertEquals(3, repository.trouverParId(modele.id()).orElseThrow().variants().size());
    }

    @Test
    void sauvegarderUnNouveauModeleEcritSesEvenementsDansLOutbox() {
        Modele modele = perceuseXr();

        repository.sauvegarder(modele);

        List<OutboxDocument> outbox = mongoTemplate.findAll(OutboxDocument.class);
        assertEquals(3, outbox.size());
        assertTrue(outbox.stream().allMatch(e -> e.statut().equals("EN_ATTENTE")));
        assertTrue(outbox.stream().allMatch(e -> e.cle().equals(modele.id().toString())));
        assertEquals(1, outbox.stream().filter(e -> e.type().equals("ModeleSoumis")).count());
        assertEquals(2, outbox.stream().filter(e -> e.type().equals("VariantAjoute")).count());
    }

    @Test
    void unVariantAjouteApresRelectureNEcritQueSonPropreEvenement() {
        Modele modele = perceuseXr();
        repository.sauvegarder(modele);

        Modele relu = repository.trouverParId(modele.id()).orElseThrow();
        relu.ajouterVariant(Map.of("puissance", "36 V", "couleur", "rouge"));
        repository.sauvegarder(relu);

        assertEquals(4L, mongoTemplate.count(new Query(), OutboxDocument.class));
    }

    @Test
    void siLEcritureDesEvenementsEchoueLeModeleNEstPasSauvegarde() {
        mongoTemplate.indexOps(OutboxDocument.class)
                .createIndex(new Index().on("type", Sort.Direction.ASC).unique());
        mongoTemplate.insert(new OutboxDocument(
                "deja-la", "ModeleSoumis", 1, "x", Instant.now(), Map.of(), "EN_ATTENTE", 0));
        Modele modele = perceuseXr();

        assertThrows(RuntimeException.class, () -> repository.sauvegarder(modele));

        assertTrue(repository.trouverParId(modele.id()).isEmpty());
    }
}