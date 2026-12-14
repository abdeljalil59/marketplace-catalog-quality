package io.github.abdeljalil59.catalogquality.catalog.infrastructure.adapter.in.rest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import io.github.abdeljalil59.catalogquality.catalog.application.port.in.ConsulterDetailModele;
import io.github.abdeljalil59.catalogquality.catalog.application.port.in.ConsulterStatistiques;
import io.github.abdeljalil59.catalogquality.catalog.application.port.in.ListerModeles;
import io.github.abdeljalil59.catalogquality.catalog.application.query.ModeleDetail;
import io.github.abdeljalil59.catalogquality.catalog.application.query.ModeleResume;
import io.github.abdeljalil59.catalogquality.catalog.application.query.StatistiqueCategorie;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

class ModeleLectureControllerTest {

    private static final UUID ID = UUID.fromString("093ceed4-5a60-4a03-8756-f2bed3fb97f0");

    private static MockMvc mvc(
            ListerModeles lister, ConsulterDetailModele detail, ConsulterStatistiques statistiques) {
        return MockMvcBuilders
                .standaloneSetup(new ModeleLectureController(lister, detail, statistiques))
                .build();
    }

    @Test
    void getModelesRetourneLaListe() throws Exception {
        MockMvc mvc = mvc(
                (categorie, vendeur, page, taille) ->
                        List.of(new ModeleResume(ID, "Perceuse XR", "Outillage", "vendeur-1", 2)),
                id -> Optional.empty(),
                () -> List.of());

        mvc.perform(get("/modeles"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].nom").value("Perceuse XR"))
                .andExpect(jsonPath("$[0].nombreDeVariants").value(2));
    }

    @Test
    void lesParametresSontTransmisEtOntDesValeursParDefaut() throws Exception {
        AtomicReference<String> recu = new AtomicReference<>();
        MockMvc mvc = mvc(
                (categorie, vendeur, page, taille) -> {
                    recu.set(categorie + "|" + vendeur + "|" + page + "|" + taille);
                    return List.of();
                },
                id -> Optional.empty(),
                () -> List.of());

        mvc.perform(get("/modeles")
                        .param("categorie", "Outillage").param("vendeur", "vendeur-1")
                        .param("page", "2").param("taille", "5"))
                .andExpect(status().isOk());
        assertEquals("Outillage|vendeur-1|2|5", recu.get());

        mvc.perform(get("/modeles")).andExpect(status().isOk());
        assertEquals("null|null|0|20", recu.get());
    }

    @Test
    void getModeleParIdentifiantRetourneLeDetail() throws Exception {
        MockMvc mvc = mvc(
                (categorie, vendeur, page, taille) -> List.of(),
                id -> Optional.of(new ModeleDetail(
                        ID, "Perceuse XR", "Outillage", "vendeur-1",
                        Map.of("marque", "Bosch"), List.of("couleur"),
                        List.of(Map.of("couleur", "rouge")))),
                () -> List.of());

        mvc.perform(get("/modeles/" + ID))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nom").value("Perceuse XR"))
                .andExpect(jsonPath("$.variants[0].couleur").value("rouge"));
    }

    @Test
    void getModeleInconnuRetourne404() throws Exception {
        MockMvc mvc = mvc(
                (categorie, vendeur, page, taille) -> List.of(),
                id -> Optional.empty(),
                () -> List.of());

        mvc.perform(get("/modeles/" + ID)).andExpect(status().isNotFound());
    }

    @Test
    void getStatistiquesRetourneLesStatistiquesParCategorie() throws Exception {
        MockMvc mvc = mvc(
                (categorie, vendeur, page, taille) -> List.of(),
                id -> Optional.empty(),
                () -> List.of(new StatistiqueCategorie("Outillage", 2, 3)));

        mvc.perform(get("/modeles/statistiques"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].categorie").value("Outillage"))
                .andExpect(jsonPath("$[0].nombreDeModeles").value(2))
                .andExpect(jsonPath("$[0].nombreDeVariants").value(3));
    }
}