package io.github.abdeljalil59.catalogquality.notification.infrastructure.adapter.in.scheduler;

import io.github.abdeljalil59.catalogquality.notification.application.port.in.ExpedierLivraisonsDues;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;

public class PlanificateurLivraisons {

    private static final Logger LOG = LoggerFactory.getLogger(PlanificateurLivraisons.class);

    private final ExpedierLivraisonsDues expedierLivraisonsDues;

    public PlanificateurLivraisons(ExpedierLivraisonsDues expedierLivraisonsDues) {
        this.expedierLivraisonsDues = expedierLivraisonsDues;
    }

    @Scheduled(fixedDelayString = "${notification.webhooks.intervalle:1000}")
    public void expedier() {
        int traitees = expedierLivraisonsDues.expedier();
        if (traitees > 0) {
            LOG.info("{} livraison(s) de webhook traitée(s)", traitees);
        }
    }
}