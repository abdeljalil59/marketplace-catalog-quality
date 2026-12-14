package io.github.abdeljalil59.catalogquality.catalog.infrastructure.adapter.out.mongo;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoClients;
import io.github.abdeljalil59.catalogquality.catalog.application.query.ModeleDetail;
import io.github.abdeljalil59.catalogquality.catalog.application.query.ModeleResume;
import io.github.abdeljalil59.catalogquality.catalog.application.query.StatistiqueCategorie;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.IntStream;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.index.IndexInfo;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.mongodb.MongoDBContainer;

@Testcontainers
class ModeleLectureMongoTest {

    @Container
    static MongoDBContainer mongo = new MongoDBContainer("mongo:8.0");

    private MongoClient client;
    private MongoTemplate mongoTemplate;
    private ModeleLectureMongo lecture;

    @BeforeEach
    void preparer() {
        client = MongoClients.create(mongo.getConnectionString());
        mongoTemplate = new MongoTemplate(client, "catalog_test_lecture");
        mongoTemplate.dropCollection(ModeleLectureDocument.class);
        lecture = new ModeleLectureMongo(mongoTemplate);
    }

    @AfterEach
    void nettoyer() {
        client.close();
    }

    private UUID inserer(String nom, String categorie, String vendeur, int nombreDeVariants) {
        UUID id = UUID.randomUUID();
        List<Map<String, String>> variants = IntStream.range(0, nombreDeVariants)
                .mapToObj(i -> Map.of("couleur", "couleur-" + i))
                .toList();
        mongoTemplate.insert(new ModeleLectureDocument(
                id.toString(), nom, categorie, vendeur,
                Map.of("marque", "Bosch"), List.of("couleur"), variants, nombreDeVariants));
        return id;
    }

    private static List<String> noms(List<ModeleResume> resumes) {
        return resumes.stream().map(ModeleResume::nom).toList();
    }

    @Test
    void listerFiltreParCategorieEtParVendeur() {
        inserer("Perceuse", "Outillage", "vendeur-1", 2);
        inserer("Scie", "Outillage", "vendeur-2", 1);
        inserer("Tournevis", "Bricolage", "vendeur-1", 0);

        assertEquals(List.of("Perceuse", "Scie"), noms(lecture.lister("Outillage", null, 0, 10)));
        assertEquals(List.of("Perceuse"), noms(lecture.lister("Outillage", "vendeur-1", 0, 10)));
        assertEquals(List.of("Perceuse", "Tournevis"), noms(lecture.lister(null, "vendeur-1", 0, 10)));
        assertEquals(3, lecture.lister(null, null, 0, 10).size());
    }

    @Test
    void listerRetourneLeNombreDeVariants() {
        inserer("Perceuse", "Outillage", "vendeur-1", 2);

        ModeleResume resume = lecture.lister(null, null, 0, 10).get(0);

        assertEquals("Perceuse", resume.nom());
        assertEquals("Outillage", resume.categorie());
        assertEquals("vendeur-1", resume.vendeur());
        assertEquals(2, resume.nombreDeVariants());
    }

    @Test
    void listerEstPagineEtTrieParNom() {
        inserer("Cc", "Outillage", "vendeur-1", 0);
        inserer("Aa", "Outillage", "vendeur-1", 0);
        inserer("Bb", "Outillage", "vendeur-1", 0);

        assertEquals(List.of("Aa", "Bb"), noms(lecture.lister(null, null, 0, 2)));
        assertEquals(List.of("Cc"), noms(lecture.lister(null, null, 1, 2)));
    }

    @Test
    void trouverDetailRetourneToutLeDetailOuVideSiInconnu() {
        UUID id = inserer("Perceuse", "Outillage", "vendeur-1", 2);

        ModeleDetail detail = lecture.trouverDetail(id).orElseThrow();

        assertEquals("Perceuse", detail.nom());
        assertEquals(Map.of("marque", "Bosch"), detail.attributs());
        assertEquals(List.of("couleur"), detail.axes());
        assertEquals(2, detail.variants().size());
        assertTrue(lecture.trouverDetail(UUID.randomUUID()).isEmpty());
    }

    @Test
    void statistiquesParCategorieCompteLesModelesEtLesVariants() {
        inserer("Perceuse", "Outillage", "vendeur-1", 2);
        inserer("Scie", "Outillage", "vendeur-2", 1);
        inserer("Tournevis", "Bricolage", "vendeur-1", 0);

        List<StatistiqueCategorie> statistiques = lecture.statistiquesParCategorie();

        assertEquals(List.of(
                new StatistiqueCategorie("Bricolage", 1, 0),
                new StatistiqueCategorie("Outillage", 2, 3)), statistiques);
    }

    @Test
    void creerLesIndexCreeLesIndexDeFiltre() {
        lecture.creerLesIndex();

        List<String> noms = mongoTemplate.indexOps(ModeleLectureDocument.class).getIndexInfo().stream()
                .map(IndexInfo::getName).toList();

        assertTrue(noms.contains("categorie_1_vendeur_1"));
        assertTrue(noms.contains("vendeur_1"));
    }
}