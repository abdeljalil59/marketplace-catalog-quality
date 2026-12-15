package io.github.abdeljalil59.catalogquality.notification.domain;

import java.time.Duration;
import java.util.List;
import java.util.Optional;

public final class PolitiqueDeRelance {

    private static final List<Duration> DELAIS = List.of(
            Duration.ofMinutes(1),
            Duration.ofMinutes(5),
            Duration.ofMinutes(30),
            Duration.ofHours(2));

    private PolitiqueDeRelance() {
    }

    public static Optional<Duration> delaiApres(int tentativesEffectuees) {
        if (tentativesEffectuees < 1) {
            throw new IllegalArgumentException("Il faut au moins une tentative effectuée");
        }
        if (tentativesEffectuees > DELAIS.size()) {
            return Optional.empty();
        }
        return Optional.of(DELAIS.get(tentativesEffectuees - 1));
    }
}