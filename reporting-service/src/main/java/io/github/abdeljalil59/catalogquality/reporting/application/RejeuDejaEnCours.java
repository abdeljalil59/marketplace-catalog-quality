package io.github.abdeljalil59.catalogquality.reporting.application;

public class RejeuDejaEnCours extends RuntimeException {

    public RejeuDejaEnCours() {
        super("Un rejeu des messages en échec est déjà en cours");
    }
}