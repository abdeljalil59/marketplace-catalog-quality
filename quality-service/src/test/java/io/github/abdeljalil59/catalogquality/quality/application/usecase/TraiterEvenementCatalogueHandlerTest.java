package io.github.abdeljalil59.catalogquality.quality.application.usecase;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.abdeljalil59.catalogquality.quality.application.ModeleInconnu;
import io.github.abdeljalil59.catalogquality.quality.application.port.in.ModeleSoumisRecu;
import io.github.abdeljalil59.catalogquality.quality.application.port.in.VariantAjouteRecu;
import io.github.abdeljalil59.catalogquality.quality.application.port.out.EvaluationRepository;
import io.github.abdeljalil59.catalogquality.quality.application.port.out.EvenementsTraites;
import io.github.abdeljalil59.catalogquality.quality.domain.Constat;
import io.github.abdeljalil59.catalogquality.quality.domain.EvaluationQualite;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class TraiterEvenementCatalogueHandlerTest {

    static class EvaluationRepositoryEnMemoire implements EvaluationRepository {
        private final Map<UUID, EvaluationQualite> evaluations = new HashMap<>();

        @Override
        public void sauvegarder(EvaluationQualite evaluation) {
            evaluations.put(evaluation.modeleId(), evaluation);
        }

        @Override
        public Optional<EvaluationQualite> trouverParModeleId(UUID modeleId) {
            return Optional.ofNullable(evaluations.get(modeleId));
        }
    }

    static class EvenementsTraitesEnMemoire implements EvenementsTraites {
        private final Set<String> identifiants = new HashSet<>();

        @Override
        public boolean dejaTraite(String eventId) {
            return identifiants.contains(eventId);
        }

        @Override
        public void marquerTraite(String eventId) {
            identifiants.add(eventId);
        }
    }

    private EvaluationRepositoryEnMemoire evaluations;
    private EvenementsTraitesEnMemoire traites;
    private TraiterEvenementCatalogueHandler handler;
    private UUID modeleId;

    @BeforeEach
    void preparer() {
        evaluations = new EvaluationRepositoryEnMemoire();
        traites = new EvenementsTraitesEnMemoire();
        handler = new TraiterEvenementCatalogueHandler(evaluations, traites);
        modeleId = UUID.randomUUID();
    }

    private ModeleSoumisRecu modeleSoumis(String eventId) {
        return new ModeleSoumisRecu(eventId, modeleId, "Perceuse XR", Map.of("marque", "Bosch"));
    }

    @Test
    void unModeleSoumisCreeUneEvaluationAvecLeConstatAucunVariant() {
        handler.traiter(modeleSoumis("evt-1"));

        EvaluationQualite evaluation = evaluations.trouverParModeleId(modeleId).orElseThrow();
        assertEquals(List.of("AUCUN_VARIANT"),
                evaluation.constats().stream().map(Constat::code).toList());
    }

    @Test
    void unVariantAjouteIncrementeLeNombreDeVariantsEtRendLEvaluationConforme() {
        handler.traiter(modeleSoumis("evt-1"));

        handler.traiter(new VariantAjouteRecu("evt-2", modeleId));

        EvaluationQualite evaluation = evaluations.trouverParModeleId(modeleId).orElseThrow();
        assertEquals(1, evaluation.nombreDeVariants());
        assertTrue(evaluation.estConforme());
    }

    @Test
    void unEvenementDejaTraiteEstIgnore() {
        handler.traiter(modeleSoumis("evt-1"));
        handler.traiter(new VariantAjouteRecu("evt-2", modeleId));

        handler.traiter(new VariantAjouteRecu("evt-2", modeleId));

        assertEquals(1, evaluations.trouverParModeleId(modeleId).orElseThrow().nombreDeVariants());
    }

    @Test
    void unVariantPourUnModeleInconnuLeveUneErreur() {
        assertThrows(ModeleInconnu.class,
                () -> handler.traiter(new VariantAjouteRecu("evt-9", modeleId)));
    }

    @Test
    void apresUneErreurLEvenementNEstPasMarqueTraiteEtPeutEtreRetraite() {
        VariantAjouteRecu variant = new VariantAjouteRecu("evt-9", modeleId);
        assertThrows(ModeleInconnu.class, () -> handler.traiter(variant));
        assertFalse(traites.dejaTraite("evt-9"));

        handler.traiter(modeleSoumis("evt-1"));
        handler.traiter(variant);

        assertEquals(1, evaluations.trouverParModeleId(modeleId).orElseThrow().nombreDeVariants());
        assertTrue(traites.dejaTraite("evt-9"));
    }
}