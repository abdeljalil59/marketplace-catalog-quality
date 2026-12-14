package io.github.abdeljalil59.catalogquality.quality.infrastructure.adapter.in.kafka;

import io.github.abdeljalil59.catalogquality.quality.application.port.in.EvenementCatalogue;
import io.github.abdeljalil59.catalogquality.quality.application.port.in.ModeleSoumisRecu;
import io.github.abdeljalil59.catalogquality.quality.application.port.in.VariantAjouteRecu;
import java.util.Map;
import java.util.UUID;
import tools.jackson.databind.json.JsonMapper;

public class TraducteurEvenementCatalogue {

    private static final JsonMapper JSON = JsonMapper.builder().build();

    @SuppressWarnings("unchecked")
    public EvenementCatalogue traduire(String json) {
        try {
            Map<String, Object> enveloppe = JSON.readValue(json, Map.class);
            String eventId = texte(enveloppe, "eventId");
            String type = texte(enveloppe, "type");
            UUID modeleId = UUID.fromString(texte(enveloppe, "aggregateId"));
            Map<String, Object> data = (Map<String, Object>) enveloppe.get("data");
            return switch (type) {
                case "ModeleSoumis" ->
                        new ModeleSoumisRecu(eventId, modeleId, texte(data, "nom"), attributs(data));
                case "VariantAjoute" -> new VariantAjouteRecu(eventId, modeleId);
                default -> throw new MessageIllisible("Type d'événement inconnu : " + type);
            };
        } catch (MessageIllisible e) {
            throw e;
        } catch (RuntimeException e) {
            throw new MessageIllisible("Message illisible : " + e.getMessage(), e);
        }
    }

    private static String texte(Map<String, Object> champs, String nom) {
        if (champs.get(nom) instanceof String valeur && !valeur.isBlank()) {
            return valeur;
        }
        throw new MessageIllisible("Champ obligatoire manquant ou invalide : " + nom);
    }

    @SuppressWarnings("unchecked")
    private static Map<String, String> attributs(Map<String, Object> data) {
        Object brut = data.get("attributs");
        return brut == null ? Map.of() : (Map<String, String>) brut;
    }
}