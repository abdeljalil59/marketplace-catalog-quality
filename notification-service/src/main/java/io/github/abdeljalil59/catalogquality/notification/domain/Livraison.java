package io.github.abdeljalil59.catalogquality.notification.domain;

import java.time.Instant;
import java.util.UUID;

public class Livraison {

    private final UUID id;
    private final String evenementId;
    private final String vendeur;
    private final String url;
    private final String corps;
    private StatutLivraison statut;
    private int tentatives;
    private Instant prochaineTentative;
    private String derniereErreur;

    private Livraison(UUID id, String evenementId, String vendeur, String url, String corps,
                      StatutLivraison statut, int tentatives, Instant prochaineTentative,
                      String derniereErreur) {
        this.id = id;
        this.evenementId = evenementId;
        this.vendeur = vendeur;
        this.url = url;
        this.corps = corps;
        this.statut = statut;
        this.tentatives = tentatives;
        this.prochaineTentative = prochaineTentative;
        this.derniereErreur = derniereErreur;
    }

    public static Livraison planifier(
            String evenementId, String vendeur, String url, String corps, Instant maintenant) {
        exigerTexte(evenementId, "L'identifiant d'événement est obligatoire");
        exigerTexte(vendeur, "Le vendeur est obligatoire");
        exigerTexte(url, "L'URL est obligatoire");
        exigerTexte(corps, "Le corps du message est obligatoire");
        return new Livraison(UUID.randomUUID(), evenementId, vendeur, url, corps,
                StatutLivraison.EN_ATTENTE, 0, maintenant, null);
    }

    public static Livraison reconstituer(
            UUID id, String evenementId, String vendeur, String url, String corps,
            StatutLivraison statut, int tentatives, Instant prochaineTentative,
            String derniereErreur) {
        return new Livraison(id, evenementId, vendeur, url, corps, statut, tentatives,
                prochaineTentative, derniereErreur);
    }

    public boolean estDue(Instant maintenant) {
        return statut == StatutLivraison.EN_ATTENTE && !maintenant.isBefore(prochaineTentative);
    }

    public void marquerLivree() {
        exigerEnAttente();
        tentatives++;
        statut = StatutLivraison.LIVREE;
        derniereErreur = null;
    }

    public void marquerEnEchec(String erreur, Instant maintenant) {
        exigerEnAttente();
        tentatives++;
        derniereErreur = erreur;
        PolitiqueDeRelance.delaiApres(tentatives).ifPresentOrElse(
                delai -> prochaineTentative = maintenant.plus(delai),
                () -> statut = StatutLivraison.ECHEC);
    }

    private void exigerEnAttente() {
        if (statut != StatutLivraison.EN_ATTENTE) {
            throw new IllegalStateException("La livraison n'est plus en attente : " + statut);
        }
    }

    private static void exigerTexte(String valeur, String message) {
        if (valeur == null || valeur.isBlank()) {
            throw new IllegalArgumentException(message);
        }
    }

    public UUID id() { return id; }
    public String evenementId() { return evenementId; }
    public String vendeur() { return vendeur; }
    public String url() { return url; }
    public String corps() { return corps; }
    public StatutLivraison statut() { return statut; }
    public int tentatives() { return tentatives; }
    public Instant prochaineTentative() { return prochaineTentative; }
    public String derniereErreur() { return derniereErreur; }
}