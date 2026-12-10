package io.github.abdeljalil59.catalogquality.catalog.application.usecase;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import io.github.abdeljalil59.catalogquality.catalog.application.ModeleIntrouvable;
import io.github.abdeljalil59.catalogquality.catalog.application.port.in.AjouterVariantCommande;
import io.github.abdeljalil59.catalogquality.catalog.application.port.in.SoumettreModeleCommande;
import io.github.abdeljalil59.catalogquality.catalog.domain.InvariantViole;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class AjouterVariantHandlerTest {

    private final ModeleRepositoryEnMemoire repository = new ModeleRepositoryEnMemoire();
    private final SoumettreModeleHandler soumettre = new SoumettreModeleHandler(repository);
    private final AjouterVariantHandler ajouter = new AjouterVariantHandler(repository);

    private UUID perceuseXrSauvegardee() {
        return soumettre.executer(new SoumettreModeleCommande(
                "Perceuse XR", "Outillage", Map.of("marque", "Bosch"),
                "vendeur-1", List.of("puissance", "couleur")));
    }

    @Test
    void leModeleExisteEtLeVariantEstValide() {
        UUID id = perceuseXrSauvegardee();

        ajouter.executer(new AjouterVariantCommande(id, Map.of("puissance", "18 V", "couleur", "rouge")));

        assertEquals(1, repository.trouverParId(id).orElseThrow().variants().size());
        assertEquals(2, repository.nombreDeSauvegardes());
    }

    @Test
    void leModeleNExistePasEstRefuseEtRienNEstSauvegarde() {
        UUID inconnu = UUID.randomUUID();

        assertThrows(ModeleIntrouvable.class, () -> ajouter.executer(
                new AjouterVariantCommande(inconnu, Map.of("puissance", "18 V", "couleur", "rouge"))));

        assertEquals(0, repository.nombreDeSauvegardes());
    }

    @Test
    void leVariantExisteDejaEstRefuseEtLeModeleNEstPasSauvegardeAUneSecondeFois() {
        UUID id = perceuseXrSauvegardee();
        Map<String, String> variant = Map.of("puissance", "18 V", "couleur", "rouge");
        ajouter.executer(new AjouterVariantCommande(id, variant));

        assertThrows(InvariantViole.class, () -> ajouter.executer(new AjouterVariantCommande(id, variant)));

        assertEquals(2, repository.nombreDeSauvegardes());
        assertEquals(1, repository.trouverParId(id).orElseThrow().variants().size());
    }
}