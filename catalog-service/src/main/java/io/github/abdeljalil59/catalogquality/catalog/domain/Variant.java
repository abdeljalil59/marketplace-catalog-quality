package io.github.abdeljalil59.catalogquality.catalog.domain;

import java.util.Map;

public record Variant(Map<String, String> valeursParAxe) {

    public Variant {
        valeursParAxe = Map.copyOf(valeursParAxe);
    }
}