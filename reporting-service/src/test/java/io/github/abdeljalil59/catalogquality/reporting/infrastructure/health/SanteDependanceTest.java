package io.github.abdeljalil59.catalogquality.reporting.infrastructure.health;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.boot.health.contributor.Health;
import org.springframework.boot.health.contributor.Status;

class SanteDependanceTest {

    @Test
    void estUpAvecLesDetailsFournisQuandLaVerificationReussit() {
        SanteDependance sante = new SanteDependance(() -> Map.of("noeuds", 1));

        Health health = sante.health();

        assertEquals(Status.UP, health.getStatus());
        assertEquals(1, health.getDetails().get("noeuds"));
    }

    @Test
    void estDownAvecLeMessageQuandLaVerificationLeveUneErreur() {
        SanteDependance sante = new SanteDependance(() -> {
            throw new IllegalStateException("kafka injoignable");
        });

        Health health = sante.health();

        assertEquals(Status.DOWN, health.getStatus());
        assertTrue(health.getDetails().get("error").toString().contains("kafka injoignable"),
                health.getDetails().toString());
    }

    @Test
    void estDownMemeQuandLErreurEstUneExceptionVerifiee() {
        SanteDependance sante = new SanteDependance(() -> {
            throw new IOException("réseau coupé");
        });

        assertEquals(Status.DOWN, sante.health().getStatus());
    }
}