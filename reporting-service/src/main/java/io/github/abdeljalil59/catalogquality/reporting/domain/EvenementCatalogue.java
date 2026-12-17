package io.github.abdeljalil59.catalogquality.reporting.domain;

import java.time.Instant;
import java.util.UUID;

public sealed interface EvenementCatalogue {

    String evenementId();

    UUID modeleId();

    Instant survenuLe();

    record ModeleSoumis(
            String evenementId,
            UUID modeleId,
            Instant survenuLe,
            String nom,
            String categorie,
            String vendeur) implements EvenementCatalogue {

        public ModeleSoumis {
            Exigences.texte(evenementId, "evenementId");
            Exigences.present(modeleId, "modeleId");
            Exigences.present(survenuLe, "survenuLe");
            Exigences.texte(nom, "nom");
            Exigences.texte(categorie, "categorie");
            Exigences.texte(vendeur, "vendeur");
        }
    }

    record VariantAjoute(
            String evenementId,
            UUID modeleId,
            Instant survenuLe) implements EvenementCatalogue {

        public VariantAjoute {
            Exigences.texte(evenementId, "evenementId");
            Exigences.present(modeleId, "modeleId");
            Exigences.present(survenuLe, "survenuLe");
        }
    }
}