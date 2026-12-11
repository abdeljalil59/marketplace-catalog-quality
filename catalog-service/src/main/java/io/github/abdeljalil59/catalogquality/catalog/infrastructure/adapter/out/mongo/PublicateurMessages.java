package io.github.abdeljalil59.catalogquality.catalog.infrastructure.adapter.out.mongo;

public interface PublicateurMessages {

    void publier(OutboxDocument evenement);
}