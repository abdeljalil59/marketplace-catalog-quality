package io.github.abdeljalil59.catalogquality.quality.infrastructure.config;

import io.github.abdeljalil59.catalogquality.quality.application.port.in.EvenementCatalogue;
import io.github.abdeljalil59.catalogquality.quality.application.port.in.TraiterEvenementCatalogue;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

public class TraiterEvenementCatalogueTransactionnel implements TraiterEvenementCatalogue {

    private final TraiterEvenementCatalogue delegue;
    private final TransactionTemplate transaction;

    public TraiterEvenementCatalogueTransactionnel(
            TraiterEvenementCatalogue delegue, PlatformTransactionManager transactionManager) {
        this.delegue = delegue;
        this.transaction = new TransactionTemplate(transactionManager);
    }

    @Override
    public void traiter(EvenementCatalogue evenement) {
        transaction.executeWithoutResult(statut -> delegue.traiter(evenement));
    }
}