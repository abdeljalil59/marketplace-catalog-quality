package io.github.abdeljalil59.catalogquality.reporting.infrastructure.adapter.in.rest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import io.github.abdeljalil59.catalogquality.reporting.application.RejeuDejaEnCours;
import io.github.abdeljalil59.catalogquality.reporting.application.port.in.RejouerMessagesEnEchec;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

class RejeuDltControllerTest {

    private static MockMvc mvc(RejouerMessagesEnEchec rejouer) {
        return MockMvcBuilders.standaloneSetup(new RejeuDltController(rejouer)).build();
    }

    @Test
    void rejouerRetourne200EtLeNombreDeMessagesRejoues() throws Exception {
        MockMvc mvc = mvc(() -> 3);

        MvcResult resultat = mvc.perform(post("/admin/dlt/rejouer")).andReturn();

        assertEquals(200, resultat.getResponse().getStatus());
        assertTrue(resultat.getResponse().getContentType().startsWith("application/json"));
        assertTrue(resultat.getResponse().getContentAsString().contains("\"rejoues\":3"),
                resultat.getResponse().getContentAsString());
    }

    @Test
    void retourne409QuandUnRejeuEstDejaEnCours() throws Exception {
        MockMvc mvc = mvc(() -> {
            throw new RejeuDejaEnCours();
        });

        MvcResult resultat = mvc.perform(post("/admin/dlt/rejouer")).andReturn();

        assertEquals(409, resultat.getResponse().getStatus());
        assertTrue(resultat.getResponse().getContentAsString().contains("déjà en cours"),
                resultat.getResponse().getContentAsString());
    }

    @Test
    void chaqueAppelDeclencheUnSeulRejeu() throws Exception {
        AtomicInteger appels = new AtomicInteger();
        MockMvc mvc = mvc(() -> appels.incrementAndGet());

        mvc.perform(post("/admin/dlt/rejouer")).andReturn();

        assertEquals(1, appels.get());
    }

    @Test
    void lAccesEnLectureEstRefuse() throws Exception {
        MockMvc mvc = mvc(() -> 0);

        MvcResult resultat = mvc.perform(get("/admin/dlt/rejouer")).andReturn();

        assertEquals(405, resultat.getResponse().getStatus());
    }
}