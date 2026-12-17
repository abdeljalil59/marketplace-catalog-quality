package io.github.abdeljalil59.catalogquality.reporting.infrastructure.health;

import java.util.Map;
import org.springframework.boot.health.contributor.Health;
import org.springframework.boot.health.contributor.HealthIndicator;

public class SanteDependance implements HealthIndicator {

    @FunctionalInterface
    public interface Verification {

        /**
         * Vérifie une dépendance : renvoie des détails si elle répond, lève une erreur sinon.
         */
        Map<String, Object> verifier() throws Exception;
    }

    private final Verification verification;

    public SanteDependance(Verification verification) {
        this.verification = verification;
    }

    @Override
    public Health health() {
        try {
            Health.Builder sante = Health.up();
            verification.verifier().forEach(sante::withDetail);
            return sante.build();
        } catch (Exception erreur) {
            return Health.down().withException(erreur).build();
        }
    }
}