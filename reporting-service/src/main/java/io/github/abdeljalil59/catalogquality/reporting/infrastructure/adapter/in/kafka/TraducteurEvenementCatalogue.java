package io.github.abdeljalil59.catalogquality.reporting.infrastructure.adapter.in.kafka;

import io.github.abdeljalil59.catalogquality.reporting.domain.EvenementCatalogue;
import io.github.abdeljalil59.catalogquality.reporting.domain.EvenementCatalogue.ModeleSoumis;
import io.github.abdeljalil59.catalogquality.reporting.domain.EvenementCatalogue.VariantAjoute;
import tools.jackson.databind.json.JsonMapper;

import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.Map;
import java.util.UUID;

public class TraducteurEvenementCatalogue {

    private static final JsonMapper JSON = JsonMapper.builder().build();

    @SuppressWarnings("unchecked")
    public EvenementCatalogue traduire(String json) {
        try {
            Map<String, Object> enveloppe = JSON.readValue(json, Map.class);
            String evenementId = texte(enveloppe, "eventId");
            String type = texte(enveloppe, "type");
            UUID modeleId = UUID.fromString(texte(enveloppe, "aggregateId"));
            Instant survenuLe = OffsetDateTime.parse(texte(enveloppe, "occurredAt")).toInstant();
            return switch (type) {
                case "ModeleSoumis" -> modeleSoumis(evenementId, modeleId, survenuLe, donnees(enveloppe));
                case "VariantAjoute" -> new VariantAjoute(evenementId, modeleId, survenuLe);
                default -> throw new MessageIllisible("Type d'événement inconnu : " + type);
            };
        } catch (MessageIllisible e) {
            throw e;
        } catch (RuntimeException e) {
            throw new MessageIllisible("Message illisible : " + e.getMessage(), e);
        }
    }

    private static ModeleSoumis modeleSoumis(
            String evenementId, UUID modeleId, Instant survenuLe, Map<String, Object> donnees) {
        return new ModeleSoumis(
                evenementId,
                modeleId,
                survenuLe,
                texte(donnees, "nom"),
                texte(donnees, "categorie"),
                texte(donnees, "vendeur"));
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> donnees(Map<String, Object> enveloppe) {
        if (enveloppe.get("data") instanceof Map<?, ?> donnees) {
            return (Map<String, Object>) donnees;
        }
        throw new MessageIllisible("Champ obligatoire manquant ou invalide : data");
    }

    private static String texte(Map<String, Object> champs, String nom) {
        if (champs.get(nom) instanceof String valeur && !valeur.isBlank()) {
            return valeur;
        }
        throw new MessageIllisible("Champ obligatoire manquant ou invalide : " + nom);
    }
}