package io.github.abdeljalil59.catalogquality.catalog.infrastructure.adapter.in.rest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import io.github.abdeljalil59.catalogquality.catalog.application.ModeleIntrouvable;
import io.github.abdeljalil59.catalogquality.catalog.application.port.in.AjouterVariant;
import io.github.abdeljalil59.catalogquality.catalog.application.port.in.AjouterVariantCommande;
import io.github.abdeljalil59.catalogquality.catalog.application.port.in.SoumettreModele;
import io.github.abdeljalil59.catalogquality.catalog.domain.InvariantViole;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

class ModeleControllerTest {

    private static final String SOUMISSION = """
            {"nom":"Perceuse XR","categorie":"Outillage","attributs":{"marque":"Bosch"},
             "vendeur":"vendeur-1","axes":["puissance","couleur"]}
            """;

    private static final String VARIANT = """
            {"valeurs":{"puissance":"18 V","couleur":"rouge"}}
            """;

    private static MockMvc mvc(SoumettreModele soumettre, AjouterVariant ajouter) {
        return MockMvcBuilders.standaloneSetup(new ModeleController(soumettre, ajouter))
                .setControllerAdvice(new GestionErreurs())
                .build();
    }

    @Test
    void soumettreUnModeleRetourne201EtSonIdentifiant() throws Exception {
        UUID id = UUID.randomUUID();
        MockMvc mvc = mvc(commande -> id, commande -> { });

        MvcResult resultat = mvc.perform(post("/modeles")
                .contentType(MediaType.APPLICATION_JSON).content(SOUMISSION)).andReturn();

        assertEquals(201, resultat.getResponse().getStatus());
        assertTrue(resultat.getResponse().getContentAsString().contains(id.toString()));
    }

    @Test
    void soumettreUnModeleInvalideRetourne422() throws Exception {
        MockMvc mvc = mvc(commande -> { throw new InvariantViole("nom vide"); }, commande -> { });

        MvcResult resultat = mvc.perform(post("/modeles")
                .contentType(MediaType.APPLICATION_JSON).content(SOUMISSION)).andReturn();

        assertEquals(422, resultat.getResponse().getStatus());
    }

    @Test
    void ajouterUnVariantRetourne201EtTransmetLesValeursAuCasDUsage() throws Exception {
        UUID id = UUID.randomUUID();
        AtomicReference<AjouterVariantCommande> recue = new AtomicReference<>();
        MockMvc mvc = mvc(commande -> id, recue::set);

        MvcResult resultat = mvc.perform(post("/modeles/" + id + "/variants")
                .contentType(MediaType.APPLICATION_JSON).content(VARIANT)).andReturn();

        assertEquals(201, resultat.getResponse().getStatus());
        assertEquals(id, recue.get().modeleId());
        assertEquals(Map.of("puissance", "18 V", "couleur", "rouge"), recue.get().valeursParAxe());
    }

    @Test
    void ajouterUnVariantAUnModeleInconnuRetourne404() throws Exception {
        MockMvc mvc = mvc(commande -> UUID.randomUUID(),
                commande -> { throw new ModeleIntrouvable(commande.modeleId()); });

        MvcResult resultat = mvc.perform(post("/modeles/" + UUID.randomUUID() + "/variants")
                .contentType(MediaType.APPLICATION_JSON).content(VARIANT)).andReturn();

        assertEquals(404, resultat.getResponse().getStatus());
    }

    @Test
    void ajouterUnVariantEnDoublonRetourne422() throws Exception {
        MockMvc mvc = mvc(commande -> UUID.randomUUID(),
                commande -> { throw new InvariantViole("Ce variant existe déjà"); });

        MvcResult resultat = mvc.perform(post("/modeles/" + UUID.randomUUID() + "/variants")
                .contentType(MediaType.APPLICATION_JSON).content(VARIANT)).andReturn();

        assertEquals(422, resultat.getResponse().getStatus());
    }
}