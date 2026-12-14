package io.github.abdeljalil59.catalogquality.catalog.infrastructure.adapter.out.mongo;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoClients;
import io.github.abdeljalil59.catalogquality.catalog.domain.Modele;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.index.Index;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.mongodb.MongoDBContainer;

@Testcontainers
class ProjectionLectureTest {

    @Container
    static MongoDBContainer mongo = new MongoDBContainer("mongo:8.0").withReplicaSet();

    private MongoClient client;
    private MongoTemplate mongoTemplate;
    private ModeleRepositoryMongo repository;

    @BeforeEach
    void preparer() {
        client = MongoClients.create(mongo.getConnectionString());
        mongoTemplate = new MongoTemplate(client, "catalog_test_projection");
        mongoTemplate.dropCollection(ModeleDocument.class);
        mongoTemplate.dropCollection(OutboxDocument.class);
        mongoTemplate.dropCollection(ModeleLectureDocument.class);
        mongoTemplate.createCollection(ModeleDocument.class);
        mongoTemplate.createCollection(OutboxDocument.class);
        mongoTemplate.createCollection(ModeleLectureDocument.class);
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

    private ModeleLectureDocument vue(Modele modele) {
        return mongoTemplate.findById(modele.id().toString(), ModeleLectureDocument.class);
    }

    @Test
    void sauvegarderUnNouveauModeleCreeSaVueDeLecture() {
        Modele modele = perceuseXr();

        repository.sauvegarder(modele);

        ModeleLectureDocument vue = vue(modele);
        assertEquals("Perceuse XR", vue.nom());
        assertEquals("Outillage", vue.categorie());
        assertEquals("vendeur-1", vue.vendeur());
        assertEquals(Map.of("marque", "Bosch"), vue.attributs());
        assertEquals(Set.of("puissance", "couleur"), Set.copyOf(vue.axes()));
        assertEquals(2, vue.variants().size());
        assertEquals(2, vue.nombreDeVariants());
        assertTrue(vue.variants().contains(Map.of("puissance", "18 V", "couleur", "rouge")));
    }

    @Test
    void unVariantAjouteApresRelectureMetAJourLaVueSansLaDupliquer() {
        Modele modele = perceuseXr();
        repository.sauvegarder(modele);

        Modele relu = repository.trouverParId(modele.id()).orElseThrow();
        relu.ajouterVariant(Map.of("puissance", "36 V", "couleur", "rouge"));
        repository.sauvegarder(relu);

        assertEquals(3, vue(modele).variants().size());
        assertEquals(3, vue(modele).nombreDeVariants());
        assertEquals(1L, mongoTemplate.count(
                new org.springframework.data.mongodb.core.query.Query(), ModeleLectureDocument.class));
    }

    @Test
    void siLEcritureEchoueLaVueDeLectureNEstPasCreee() {
        mongoTemplate.indexOps(OutboxDocument.class)
                .createIndex(new Index().on("type", Sort.Direction.ASC).unique());
        mongoTemplate.insert(new OutboxDocument(
                "deja-la", "ModeleSoumis", 1, "x", Instant.now(), Map.of(), "EN_ATTENTE", 0));
        Modele modele = perceuseXr();

        assertThrows(RuntimeException.class, () -> repository.sauvegarder(modele));

        assertNull(vue(modele));
    }
}