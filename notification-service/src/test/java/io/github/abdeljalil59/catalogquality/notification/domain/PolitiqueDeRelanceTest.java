package io.github.abdeljalil59.catalogquality.notification.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Duration;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class PolitiqueDeRelanceTest {

    @Test
    void lesDelaisAugmententApresChaqueEchec() {
        assertEquals(Optional.of(Duration.ofMinutes(1)), PolitiqueDeRelance.delaiApres(1));
        assertEquals(Optional.of(Duration.ofMinutes(5)), PolitiqueDeRelance.delaiApres(2));
        assertEquals(Optional.of(Duration.ofMinutes(30)), PolitiqueDeRelance.delaiApres(3));
        assertEquals(Optional.of(Duration.ofHours(2)), PolitiqueDeRelance.delaiApres(4));
    }

    @Test
    void apresLaCinquiemeTentativeOnAbandonne() {
        assertTrue(PolitiqueDeRelance.delaiApres(5).isEmpty());
        assertTrue(PolitiqueDeRelance.delaiApres(9).isEmpty());
    }

    @Test
    void zeroTentativeEstRefuse() {
        assertThrows(IllegalArgumentException.class, () -> PolitiqueDeRelance.delaiApres(0));
    }
}