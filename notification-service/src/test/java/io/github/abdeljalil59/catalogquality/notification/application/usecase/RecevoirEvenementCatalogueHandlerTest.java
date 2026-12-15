package io.github.abdeljalil59.catalogquality.notification.application.usecase;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.abdeljalil59.catalogquality.notification.application.port.in.EvenementADiffuser;
import io.github.abdeljalil59.catalogquality.notification.application.port.in.ModeleSoumisRecu;
import io.github.abdeljalil59.catalogquality.notification.application.port.in.VariantAjouteRecu;
import io.github.abdeljalil59.catalogquality.notification.application.port.out.RegistreModeles;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class RecevoirEvenementCatalogueHandlerTest {

    static class RegistreEnMemoire implements RegistreModeles {
        final Map<String, String> vendeurParModele = new HashMap<>();

        @Override
        public void enregistrer(String modeleId, String vendeur) {
            vendeurParModele.put(modeleId, vendeur);
        }

        @Override
        public Optional<String> vendeurDe(String modeleId) {
            return Optional.ofNullable(vendeurParModele.get(modeleId));
        }
    }

    private RegistreEnMemoire registre;
    private List<EvenementADiffuser> diffuses;
    private RecevoirEvenementCatalogueHandler handler;

    @BeforeEach
    void preparer() {
        registre = new RegistreEnMemoire();
        diffuses = new ArrayList<>();
        handler = new RecevoirEvenementCatalogueHandler(registre, diffuses::add);
    }

    @Test
    void unModeleSoumisEstRetenuEtDiffuseAuVendeur() {
        handler.recevoir(new ModeleSoumisRecu("evt-1", "modele-1", "vendeur-1", "{\"a\":1}"));

        assertEquals(Optional.of("vendeur-1"), registre.vendeurDe("modele-1"));
        assertEquals(List.of(new EvenementADiffuser("evt-1", "vendeur-1", "{\"a\":1}")), diffuses);
    }

    @Test
    void unVariantAjouteEstDiffuseAuVendeurDeSonModele() {
        handler.recevoir(new ModeleSoumisRecu("evt-1", "modele-1", "vendeur-1", "{}"));
        handler.recevoir(new ModeleSoumisRecu("evt-2", "modele-2", "vendeur-2", "{}"));
        diffuses.clear();

        handler.recevoir(new VariantAjouteRecu("evt-3", "modele-2", "{\"v\":1}"));

        assertEquals(List.of(new EvenementADiffuser("evt-3", "vendeur-2", "{\"v\":1}")), diffuses);
    }

    @Test
    void unVariantPourUnModeleInconnuNEstPasDiffuse() {
        handler.recevoir(new VariantAjouteRecu("evt-1", "modele-inconnu", "{}"));

        assertTrue(diffuses.isEmpty());
    }
}