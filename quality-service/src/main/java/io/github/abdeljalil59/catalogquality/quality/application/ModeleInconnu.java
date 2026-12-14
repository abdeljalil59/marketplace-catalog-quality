package io.github.abdeljalil59.catalogquality.quality.application;

import java.util.UUID;

public class ModeleInconnu extends RuntimeException {

    public ModeleInconnu(UUID modeleId) {
        super("Aucune évaluation pour le modèle " + modeleId);
    }
}