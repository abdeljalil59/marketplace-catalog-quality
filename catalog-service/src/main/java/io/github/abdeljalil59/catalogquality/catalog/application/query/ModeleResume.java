package io.github.abdeljalil59.catalogquality.catalog.application.query;

import java.util.UUID;

public record ModeleResume(
        UUID id, String nom, String categorie, String vendeur, int nombreDeVariants) {
}