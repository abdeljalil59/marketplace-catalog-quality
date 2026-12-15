package io.github.abdeljalil59.catalogquality.notification.infrastructure.adapter.in.kafka;

import io.github.abdeljalil59.catalogquality.notification.application.port.in.EvenementCatalogue;
import io.github.abdeljalil59.catalogquality.notification.application.port.in.ModeleSoumisRecu;
import io.github.abdeljalil59.catalogquality.notification.application.port.in.VariantAjouteRecu;
import java.util.Map;
import tools.jackson.databind.json.JsonMapper;

public class TraducteurEvenementCatalogue {

    private static final JsonMapper JSON = JsonMapper.builder().build();

    public EvenementCatalogue traduire(String json) {
        try {
            Map<String, Object> enveloppe = lireObjet(json);
            String evenementId = texte(enveloppe, "eventId");
            String type = texte(enveloppe, "type");
            String modeleId = texte(enveloppe, "aggregateId");
            return switch (type) {
                case "ModeleSoumis" -> new ModeleSoumisRecu(
                        evenementId, modeleId, texte(objet(enveloppe, "data"), "vendeur"), json);
                case "VariantAjoute" -> new VariantAjouteRecu(evenementId, modeleId, json);
                default -> throw new MessageIllisible("Type d'événement inconnu : " + type);
            };
        } catch (MessageIllisible e) {
            throw e;
        } catch (RuntimeException e) {
            throw new MessageIllisible("Message illisible : " + e.getMessage(), e);
        }
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> lireObjet(String json) {
        Object lu = JSON.readValue(json, Object.class);
        if (lu instanceof Map<?, ?> objet) {
            return (Map<String, Object>) objet;
        }
        throw new MessageIllisible("Le message n'est pas un objet JSON");
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> objet(Map<String, Object> champs, String nom) {
        if (champs.get(nom) instanceof Map<?, ?> valeur) {
            return (Map<String, Object>) valeur;
        }
        throw new MessageIllisible("Champ obligatoire manquant ou invalide : " + nom);
    }

    private static String texte(Map<String, Object> champs, String nom) {
        if (champs.get(nom) instanceof String valeur && !valeur.isBlank()) {
            return valeur;
        }
        throw new MessageIllisible("Champ obligatoire manquant ou invalide : " + nom);
    }
}