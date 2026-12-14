package io.github.abdeljalil59.catalogquality.quality.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class EvaluationQualiteTest {

    private static List<String> codes(EvaluationQualite evaluation) {
        return evaluation.constats().stream().map(Constat::code).toList();
    }

    @Test
    void unModeleCompletAvecUnVariantEstConforme() {
        EvaluationQualite evaluation = EvaluationQualite.creer(
                UUID.randomUUID(), "Perceuse XR", Map.of("marque", "Bosch"));

        evaluation.ajouterVariant();

        assertTrue(evaluation.estConforme());
        assertTrue(evaluation.constats().isEmpty());
        assertEquals(1, evaluation.nombreDeVariants());
    }

    @Test
    void aLaCreationUnModeleSansVariantALeConstatAucunVariant() {
        EvaluationQualite evaluation = EvaluationQualite.creer(
                UUID.randomUUID(), "Perceuse XR", Map.of("marque", "Bosch"));

        assertFalse(evaluation.estConforme());
        assertEquals(List.of("AUCUN_VARIANT"), codes(evaluation));
    }

    @Test
    void ajouterUnVariantFaitDisparaitreLeConstatAucunVariant() {
        EvaluationQualite evaluation = EvaluationQualite.creer(
                UUID.randomUUID(), "Perceuse XR", Map.of("marque", "Bosch"));

        evaluation.ajouterVariant();

        assertFalse(codes(evaluation).contains("AUCUN_VARIANT"));
    }

    @Test
    void unNomDeMoinsDeCinqCaracteresProduitLeConstatNomTropCourt() {
        EvaluationQualite evaluation = EvaluationQualite.creer(
                UUID.randomUUID(), "Scie", Map.of("marque", "Makita"));
        evaluation.ajouterVariant();

        assertEquals(List.of("NOM_TROP_COURT"), codes(evaluation));
    }

    @Test
    void unNomDeCinqCaracteresEstAccepte() {
        EvaluationQualite evaluation = EvaluationQualite.creer(
                UUID.randomUUID(), "Scies", Map.of("marque", "Makita"));
        evaluation.ajouterVariant();

        assertTrue(evaluation.estConforme());
    }

    @Test
    void uneMarqueAbsenteOuVideProduitLeConstatMarqueAbsente() {
        EvaluationQualite sansMarque = EvaluationQualite.creer(
                UUID.randomUUID(), "Perceuse XR", Map.of());
        sansMarque.ajouterVariant();
        EvaluationQualite marqueVide = EvaluationQualite.creer(
                UUID.randomUUID(), "Perceuse XR", Map.of("marque", "  "));
        marqueVide.ajouterVariant();

        assertEquals(List.of("MARQUE_ABSENTE"), codes(sansMarque));
        assertEquals(List.of("MARQUE_ABSENTE"), codes(marqueVide));
    }

    @Test
    void plusieursReglesVioleesDonnentPlusieursConstatsDansLOrdreDesRegles() {
        EvaluationQualite evaluation = EvaluationQualite.creer(
                UUID.randomUUID(), "Ab", Map.of());

        assertEquals(
                List.of("NOM_TROP_COURT", "MARQUE_ABSENTE", "AUCUN_VARIANT"),
                codes(evaluation));
    }

    @Test
    void reconstituerRecalculeLesConstatsAPartirDeLEtatStocke() {
        EvaluationQualite evaluation = EvaluationQualite.reconstituer(
                UUID.randomUUID(), "Perceuse XR", Map.of("marque", "Bosch"), 2);

        assertEquals(2, evaluation.nombreDeVariants());
        assertTrue(evaluation.estConforme());
    }
}