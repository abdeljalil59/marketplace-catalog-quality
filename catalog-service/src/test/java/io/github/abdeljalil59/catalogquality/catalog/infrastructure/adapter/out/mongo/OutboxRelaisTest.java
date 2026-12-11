package io.github.abdeljalil59.catalogquality.catalog.infrastructure.adapter.out.mongo;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoClients;
import io.github.abdeljalil59.catalogquality.catalog.domain.Modele;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.mongodb.MongoDBContainer;

@Testcontainers
class OutboxRelaisTest {

    @Container
    static MongoDBContainer mongo = new MongoDBContainer("mongo:8.0").withReplicaSet();

    private MongoClient client;
    private MongoTemplate mongoTemplate;
    private List<OutboxDocument> publies;

    @BeforeEach
    void preparer() {
        client = MongoClients.create(mongo.getConnectionString());
        mongoTemplate = new MongoTemplate(client, "catalog_test_relais");
        mongoTemplate.dropCollection(ModeleDocument.class);
        mongoTemplate.dropCollection(OutboxDocument.class);
        mongoTemplate.createCollection(ModeleDocument.class);
        mongoTemplate.createCollection(OutboxDocument.class);
        publies = new ArrayList<>();

        Modele modele = Modele.soumettre(
                "Perceuse XR", "Outillage", Map.of("marque", "Bosch"),
                "vendeur-1", List.of("puissance", "couleur"));
        modele.ajouterVariant(Map.of("puissance", "18 V", "couleur", "rouge"));
        new ModeleRepositoryMongo(mongoTemplate).sauvegarder(modele);
    }

    @AfterEach
    void nettoyer() {
        client.close();
    }

    private long nombreAvecStatut(String statut) {
        return mongoTemplate.count(
                new Query(Criteria.where("statut").is(statut)), OutboxDocument.class);
    }

    @Test
    void relayerPublieLesEvenementsEnAttenteEtLesMarqueEnvoyes() {
        OutboxRelais relais = new OutboxRelais(mongoTemplate, publies::add);

        int nombre = relais.relayer();

        assertEquals(2, nombre);
        assertEquals(2, publies.size());
        assertEquals(0L, nombreAvecStatut("EN_ATTENTE"));
        assertEquals(2L, nombreAvecStatut("ENVOYE"));
    }

    @Test
    void unDeuxiemeRelaiNeRepublieRien() {
        OutboxRelais relais = new OutboxRelais(mongoTemplate, publies::add);
        relais.relayer();

        int nombre = relais.relayer();

        assertEquals(0, nombre);
        assertEquals(2, publies.size());
    }

    @Test
    void siLaPublicationEchoueLEvenementResteEnAttente() {
        OutboxRelais relais = new OutboxRelais(mongoTemplate, evenement -> {
            throw new IllegalStateException("Kafka est en panne");
        });

        assertThrows(IllegalStateException.class, relais::relayer);

        assertEquals(2L, nombreAvecStatut("EN_ATTENTE"));
        assertEquals(0L, nombreAvecStatut("ENVOYE"));
        assertTrue(publies.isEmpty());
    }


    @Test
    void lesEvenementsSontPublieesDansLOrdreOuIlsOntEteProduits() {
        OutboxRelais relais = new OutboxRelais(mongoTemplate, publies::add);

        relais.relayer();

        assertEquals("ModeleSoumis", publies.get(0).type());
        assertEquals("VariantAjoute", publies.get(1).type());
        assertEquals(List.of(0, 1), publies.stream().map(OutboxDocument::rang).toList());
    }


    @Test
    void unEvenementImpubliableEstMarqueEchecEtLesAutresClesContinuent() {
        Modele autre = Modele.soumettre(
                "Scie", "Outillage", Map.of("marque", "Makita"),
                "vendeur-2", List.of("taille"));
        new ModeleRepositoryMongo(mongoTemplate).sauvegarder(autre);
        OutboxRelais relais = new OutboxRelais(mongoTemplate, evenement -> {
            if (evenement.cle().equals(autre.id().toString())) {
                throw new EvenementImpubliable("trop gros");
            }
            publies.add(evenement);
        });

        int nombre = relais.relayer();

        assertEquals(2, nombre);
        assertEquals(2, publies.size());
        assertEquals(2L, nombreAvecStatut("ENVOYE"));
        assertEquals(1L, nombreAvecStatut("ECHEC"));
        assertEquals(0L, nombreAvecStatut("EN_ATTENTE"));
    }

    @Test
    void lesEvenementsSuivantsDeLaMemeCleRestentBloquesApresUnEchec() {
        OutboxRelais relais = new OutboxRelais(mongoTemplate, evenement -> {
            if (evenement.type().equals("ModeleSoumis")) {
                throw new EvenementImpubliable("trop gros");
            }
            publies.add(evenement);
        });

        relais.relayer();
        int secondPassage = relais.relayer();

        assertEquals(0, secondPassage);
        assertTrue(publies.isEmpty());
        assertEquals(1L, nombreAvecStatut("ECHEC"));
        assertEquals(1L, nombreAvecStatut("EN_ATTENTE"));
    }
}