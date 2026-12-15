package io.github.abdeljalil59.catalogquality.notification.infrastructure.adapter.in.scheduler;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;

class PlanificateurLivraisonsTest {

    @Test
    void chaqueTopLanceUneExpeditionDesLivraisonsDues() {
        AtomicInteger expeditions = new AtomicInteger();
        PlanificateurLivraisons planificateur = new PlanificateurLivraisons(() -> {
            expeditions.incrementAndGet();
            return 0;
        });

        planificateur.expedier();
        planificateur.expedier();

        assertEquals(2, expeditions.get());
    }
}