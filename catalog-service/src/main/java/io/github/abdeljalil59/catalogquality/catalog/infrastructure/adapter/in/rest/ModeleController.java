package io.github.abdeljalil59.catalogquality.catalog.infrastructure.adapter.in.rest;

import io.github.abdeljalil59.catalogquality.catalog.application.port.in.AjouterVariant;
import io.github.abdeljalil59.catalogquality.catalog.application.port.in.AjouterVariantCommande;
import io.github.abdeljalil59.catalogquality.catalog.application.port.in.SoumettreModele;
import io.github.abdeljalil59.catalogquality.catalog.application.port.in.SoumettreModeleCommande;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/modeles")
public class ModeleController {

    private final SoumettreModele soumettreModele;
    private final AjouterVariant ajouterVariant;

    public ModeleController(SoumettreModele soumettreModele, AjouterVariant ajouterVariant) {
        this.soumettreModele = soumettreModele;
        this.ajouterVariant = ajouterVariant;
    }

    @PostMapping
    public ResponseEntity<SoumettreModeleReponse> soumettre(@RequestBody SoumettreModeleRequete requete) {
        UUID id = soumettreModele.executer(new SoumettreModeleCommande(
                requete.nom(),
                requete.categorie(),
                requete.attributs(),
                requete.vendeur(),
                requete.axes()));
        return ResponseEntity.status(HttpStatus.CREATED).body(new SoumettreModeleReponse(id));
    }

    @PostMapping("/{id}/variants")
    public ResponseEntity<VariantReponse> ajouterVariant(
            @PathVariable("id") UUID id,
            @RequestBody AjouterVariantRequete requete) {
        ajouterVariant.executer(new AjouterVariantCommande(id, requete.valeurs()));
        return ResponseEntity.status(HttpStatus.CREATED).body(new VariantReponse(requete.valeurs()));
    }
}