package io.github.abdeljalil59.catalogquality.reporting.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.abdeljalil59.catalogquality.reporting.application.port.out.RejeuDeLaDlt;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;

class RejouerMessagesEnEchecHandlerTest {

    @Test
    void renvoieLeNombreDeMessagesRejoues() {
        RejouerMessagesEnEchecHandler handler = new RejouerMessagesEnEchecHandler(() -> 3);

        assertEquals(3, handler.executer());
    }

    @Test
    void refuseUnSecondRejeuPendantQuUnRejeuEstEnCours() throws Exception {
        CountDownLatch demarre = new CountDownLatch(1);
        CountDownLatch libere = new CountDownLatch(1);
        RejouerMessagesEnEchecHandler handler = new RejouerMessagesEnEchecHandler(() -> {
            demarre.countDown();
            attendre(libere);
            return 1;
        });
        Thread premier = new Thread(handler::executer);
        premier.start();
        assertTrue(demarre.await(5, TimeUnit.SECONDS));

        assertThrows(RejeuDejaEnCours.class, handler::executer);

        libere.countDown();
        premier.join(5_000);
    }

    @Test
    void autoriseUnNouveauRejeuQuandLePrecedentEstTermine() {
        AtomicInteger appels = new AtomicInteger();
        RejouerMessagesEnEchecHandler handler =
                new RejouerMessagesEnEchecHandler(() -> appels.incrementAndGet());

        handler.executer();
        handler.executer();

        assertEquals(2, appels.get());
    }

    @Test
    void libereLeVerrouMemeQuandLeRejeuEchoue() {
        AtomicInteger appels = new AtomicInteger();
        RejeuDeLaDlt rejeu = () -> {
            if (appels.incrementAndGet() == 1) {
                throw new IllegalStateException("kafka indisponible");
            }
            return 2;
        };
        RejouerMessagesEnEchecHandler handler = new RejouerMessagesEnEchecHandler(rejeu);

        assertThrows(IllegalStateException.class, handler::executer);

        assertEquals(2, handler.executer());
    }

    private static void attendre(CountDownLatch verrou) {
        try {
            verrou.await(5, TimeUnit.SECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}