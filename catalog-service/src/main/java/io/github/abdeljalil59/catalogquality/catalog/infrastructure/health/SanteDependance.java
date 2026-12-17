package io.github.abdeljalil59.catalogquality.catalog.infrastructure.health;

import java.util.Map;
import org.springframework.boot.health.contributor.Health;
import org.springframework.boot.health.contributor.HealthIndicator;

public class SanteDependance implements HealthIndicator {

    @FunctionalInterface
    public interface Verification {
        Map<String, Object> verifier() throws Exception;
    }

    private final Verification verification;

    public SanteDependance(Verification verification) {
        this.verification = verification;
    }

    @Override
    public Health health() {
        try {
            return Health.up().withDetails(verification.verifier()).build();
        } catch (Exception e) {
            return Health.down().withException(e).build();
        }
    }
}