package io.github.abdeljalil59.catalogquality.catalog.application.usecase;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import io.github.abdeljalil59.catalogquality.catalog.application.port.out.ModeleLectureRepository;
import io.github.abdeljalil59.catalogquality.catalog.application.query.ModeleDetail;
import io.github.abdeljalil59.catalogquality.catalog.application.query.ModeleResume;
import io.github.abdeljalil59.catalogquality.catalog.application.query.StatistiqueCategorie;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class ListerModelesHandlerTest {

    static class LectureEspion implements ModeleLectureRepository {
        String categorie;
        String vendeur;
        int page;
        int taille;

        @Override
        public List<ModeleResume> lister(String categorie, String vendeur, int page, int taille) {
            this.categorie = categorie;
            this.vendeur = vendeur;
            this.page = page;
            this.taille = taille;
            return List.of();
        }

        @Override
        public Optional<ModeleDetail> trouverDetail(UUID id) {
            return Optional.empty();
        }

        @Override
        public List<StatistiqueCategorie> statistiquesParCategorie() {
            return List.of();
        }
    }

    private LectureEspion lecture;
    private ListerModelesHandler handler;

    @BeforeEach
    void preparer() {
        lecture = new LectureEspion();
        handler = new ListerModelesHandler(lecture);
    }

    @Test
    void desFiltresVidesDeviennentNullEtLesAutresSontNettoyes() {
        handler.lister("  ", "", 0, 20);
        assertNull(lecture.categorie);
        assertNull(lecture.vendeur);

        handler.lister(" Outillage ", "vendeur-1", 0, 20);
        assertEquals("Outillage", lecture.categorie);
        assertEquals("vendeur-1", lecture.vendeur);
    }

    @Test
    void laTailleDePageEstBorneeEntre1Et100() {
        handler.lister(null, null, 0, 1000);
        assertEquals(100, lecture.taille);

        handler.lister(null, null, 0, 0);
        assertEquals(1, lecture.taille);

        handler.lister(null, null, 0, -5);
        assertEquals(1, lecture.taille);
    }

    @Test
    void unePageNegativeDevientZero() {
        handler.lister(null, null, -3, 20);

        assertEquals(0, lecture.page);
    }
}