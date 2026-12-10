package io.github.abdeljalil59.catalogquality.catalog.application;

import java.util.UUID;

public class ModeleIntrouvable extends RuntimeException {

    public ModeleIntrouvable(UUID id) {
        super("Modèle introuvable : " + id);
    }
}