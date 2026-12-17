package io.github.abdeljalil59.catalogquality.catalog.infrastructure.health;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.boot.health.contributor.Health;
import org.springframework.boot.health.contributor.Status;

class SanteDependanceTest {

    @Test
    void est_up_avec_les_details_quand_la_verification_reussit() {
        SanteDependance sante = new SanteDependance(() -> Map.of("noeuds", 1));

        Health health = sante.health();

        assertThat(health.getStatus()).isEqualTo(Status.UP);
        assertThat(health.getDetails()).containsEntry("noeuds", 1);
    }

    @Test
    void est_down_quand_la_verification_echoue() {
        SanteDependance sante = new SanteDependance(() -> {
            throw new IllegalStateException("kafka injoignable");
        });

        Health health = sante.health();

        assertThat(health.getStatus()).isEqualTo(Status.DOWN);
        assertThat(health.getDetails()).containsKey("error");
    }

    @Test
    void indique_la_cause_de_l_echec_dans_les_details() {
        SanteDependance sante = new SanteDependance(() -> {
            throw new IllegalStateException("kafka injoignable");
        });

        Health health = sante.health();

        assertThat(health.getDetails().get("error").toString()).contains("kafka injoignable");
    }
}