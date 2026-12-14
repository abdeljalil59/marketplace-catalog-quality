package io.github.abdeljalil59.catalogquality.catalog.infrastructure.adapter.in.rest;

import io.github.abdeljalil59.catalogquality.catalog.application.port.in.ConsulterDetailModele;
import io.github.abdeljalil59.catalogquality.catalog.application.port.in.ConsulterStatistiques;
import io.github.abdeljalil59.catalogquality.catalog.application.port.in.ListerModeles;
import io.github.abdeljalil59.catalogquality.catalog.application.query.ModeleDetail;
import io.github.abdeljalil59.catalogquality.catalog.application.query.ModeleResume;
import io.github.abdeljalil59.catalogquality.catalog.application.query.StatistiqueCategorie;
import java.util.List;
import java.util.UUID;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class ModeleLectureController {

    private final ListerModeles lister;
    private final ConsulterDetailModele detail;
    private final ConsulterStatistiques statistiques;

    public ModeleLectureController(
            ListerModeles lister, ConsulterDetailModele detail, ConsulterStatistiques statistiques) {
        this.lister = lister;
        this.detail = detail;
        this.statistiques = statistiques;
    }

    @GetMapping("/modeles")
    public List<ModeleResume> lister(
            @RequestParam(name = "categorie", required = false) String categorie,
            @RequestParam(name = "vendeur", required = false) String vendeur,
            @RequestParam(name = "page", defaultValue = "0") int page,
            @RequestParam(name = "taille", defaultValue = "20") int taille) {
        return lister.lister(categorie, vendeur, page, taille);
    }

    @GetMapping("/modeles/statistiques")
    public List<StatistiqueCategorie> statistiques() {
        return statistiques.consulter();
    }

    @GetMapping("/modeles/{id}")
    public ResponseEntity<ModeleDetail> detail(@PathVariable("id") UUID id) {
        return detail.consulter(id)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }
}