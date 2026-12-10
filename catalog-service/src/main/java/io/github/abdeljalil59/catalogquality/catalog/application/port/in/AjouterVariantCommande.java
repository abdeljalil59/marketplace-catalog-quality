package io.github.abdeljalil59.catalogquality.catalog.application.port.in;

import java.util.Map;
import java.util.UUID;

public record AjouterVariantCommande(UUID modeleId, Map<String, String> valeursParAxe) {
}