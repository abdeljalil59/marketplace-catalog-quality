package io.github.abdeljalil59.catalogquality.catalog.application.usecase;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.abdeljalil59.catalogquality.catalog.application.port.in.SoumettreModeleCommande;
import io.github.abdeljalil59.catalogquality.catalog.domain.InvariantViole;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class SoumettreModeleHandlerTest {

    private final ModeleRepositoryEnMemoire repository = new ModeleRepositoryEnMemoire();
    private final SoumettreModeleHandler handler = new SoumettreModeleHandler(repository);

    @Test
    void soumettreUnModeleValideLeSauvegardeEtRetourneSonIdentifiant() {
        UUID id = handler.executer(new SoumettreModeleCommande(
                "Perceuse XR", "Outillage", Map.of("marque", "Bosch"),
                "vendeur-1", List.of("puissance", "couleur")));

        assertTrue(repository.trouverParId(id).isPresent());
        assertEquals(1, repository.nombreDeSauvegardes());
    }

    @Test
    void soumettreUnModeleSansNomEstRefuseEtRienNEstSauvegarde() {
        assertThrows(InvariantViole.class, () -> handler.executer(new SoumettreModeleCommande(
                "", "Outillage", Map.of(), "vendeur-1", List.of("puissance"))));

        assertEquals(0, repository.nombreDeSauvegardes());
    }
}