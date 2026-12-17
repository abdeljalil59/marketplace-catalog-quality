package io.github.abdeljalil59.catalogquality.reporting.infrastructure.adapter.in.rest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import io.github.abdeljalil59.catalogquality.reporting.application.port.in.ConsulterStatistiques;
import io.github.abdeljalil59.catalogquality.reporting.domain.StatistiquesCatalogue;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

class StatistiquesControllerTest {

    private static MockMvc mvc(ConsulterStatistiques consulter) {
        return MockMvcBuilders.standaloneSetup(new StatistiquesController(consulter)).build();
    }

    @Test
    void consulterLesStatistiquesRetourne200EnJson() throws Exception {
        MockMvc mvc = mvc(() -> StatistiquesCatalogue.vide());

        MvcResult resultat = mvc.perform(get("/statistiques")).andReturn();

        assertEquals(200, resultat.getResponse().getStatus());
        assertTrue(resultat.getResponse().getContentType().startsWith("application/json"));
    }

    @Test
    void lePayloadContientLesTroisIndicateurs() throws Exception {
        MockMvc mvc = mvc(() -> StatistiquesCatalogue.vide());

        String corps = mvc.perform(get("/statistiques")).andReturn()
                .getResponse().getContentAsString();

        assertTrue(corps.contains("\"modelesParCategorie\""), corps);
        assertTrue(corps.contains("\"modelesParVendeur\""), corps);
        assertTrue(corps.contains("\"variants\""), corps);
    }

    @Test
    void chaqueAppelInterrogeLeCasDUsageUneFois() throws Exception {
        AtomicInteger appels = new AtomicInteger();
        MockMvc mvc = mvc(() -> {
            appels.incrementAndGet();
            return StatistiquesCatalogue.vide();
        });

        mvc.perform(get("/statistiques")).andReturn();

        assertEquals(1, appels.get());
    }

    @Test
    void lAccesEstEnLectureSeule() throws Exception {
        MockMvc mvc = mvc(() -> StatistiquesCatalogue.vide());

        MvcResult resultat = mvc.perform(post("/statistiques")).andReturn();

        assertEquals(405, resultat.getResponse().getStatus());
    }
}