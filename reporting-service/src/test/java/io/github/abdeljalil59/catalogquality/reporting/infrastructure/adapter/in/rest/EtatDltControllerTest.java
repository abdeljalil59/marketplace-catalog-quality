package io.github.abdeljalil59.catalogquality.reporting.infrastructure.adapter.in.rest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import io.github.abdeljalil59.catalogquality.reporting.application.port.in.ConsulterMessagesEnAttente;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

class EtatDltControllerTest {

    private static MockMvc mvc(ConsulterMessagesEnAttente consulter) {
        return MockMvcBuilders.standaloneSetup(new EtatDltController(consulter)).build();
    }

    @Test
    void consulterRetourne200EtLeNombreDeMessagesEnAttente() throws Exception {
        MockMvc mvc = mvc(() -> 4L);

        MvcResult resultat = mvc.perform(get("/admin/dlt")).andReturn();

        assertEquals(200, resultat.getResponse().getStatus());
        assertTrue(resultat.getResponse().getContentType().startsWith("application/json"));
        assertTrue(resultat.getResponse().getContentAsString().contains("\"enAttente\":4"),
                resultat.getResponse().getContentAsString());
    }

    @Test
    void uneDltVideRetourneZero() throws Exception {
        MockMvc mvc = mvc(() -> 0L);

        MvcResult resultat = mvc.perform(get("/admin/dlt")).andReturn();

        assertTrue(resultat.getResponse().getContentAsString().contains("\"enAttente\":0"),
                resultat.getResponse().getContentAsString());
    }

    @Test
    void chaqueAppelInterrogeLeCasDUsageUneFois() throws Exception {
        AtomicInteger appels = new AtomicInteger();
        MockMvc mvc = mvc(() -> appels.incrementAndGet());

        mvc.perform(get("/admin/dlt")).andReturn();

        assertEquals(1, appels.get());
    }

    @Test
    void lEcritureEstRefusee() throws Exception {
        MockMvc mvc = mvc(() -> 0L);

        MvcResult resultat = mvc.perform(post("/admin/dlt")).andReturn();

        assertEquals(405, resultat.getResponse().getStatus());
    }
}