package io.github.abdeljalil59.catalogquality.reporting.application;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class ConsulterMessagesEnAttenteHandlerTest {

    @Test
    void renvoieLeNombreDeMessagesEnAttenteDonneParLaSurveillance() {
        ConsulterMessagesEnAttenteHandler handler = new ConsulterMessagesEnAttenteHandler(() -> 5L);

        assertEquals(5L, handler.executer());
    }
}