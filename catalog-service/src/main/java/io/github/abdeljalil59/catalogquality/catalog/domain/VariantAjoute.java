package io.github.abdeljalil59.catalogquality.catalog.domain;

import java.util.Map;
import java.util.UUID;

public record VariantAjoute(UUID modeleId, Map<String, String> valeursParAxe) implements EvenementDomaine {
}