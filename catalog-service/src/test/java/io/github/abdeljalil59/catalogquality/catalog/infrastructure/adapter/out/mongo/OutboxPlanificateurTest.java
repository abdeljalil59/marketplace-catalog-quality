package io.github.abdeljalil59.catalogquality.catalog.infrastructure.adapter.out.mongo;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;

class OutboxPlanificateurTest {

    @Test
    void declencherAppelleLeRelais() {
        AtomicInteger appels = new AtomicInteger();
        OutboxPlanificateur planificateur = new OutboxPlanificateur(() -> {
            appels.incrementAndGet();
            return 0;
        });

        planificateur.declencher();

        assertEquals(1, appels.get());
    }

    @Test
    void uneErreurDuRelaisNeSortPasDuPlanificateur() {
        OutboxPlanificateur planificateur = new OutboxPlanificateur(() -> {
            throw new IllegalStateException("Kafka est en panne");
        });

        assertDoesNotThrow(planificateur::declencher);
    }

    @Test
    void apresUneErreurLePassageSuivantRelaieEncore() {
        AtomicInteger appels = new AtomicInteger();
        OutboxPlanificateur planificateur = new OutboxPlanificateur(() -> {
            if (appels.incrementAndGet() == 1) {
                throw new IllegalStateException("Kafka est en panne");
            }
            return 1;
        });

        planificateur.declencher();
        planificateur.declencher();

        assertEquals(2, appels.get());
    }
}