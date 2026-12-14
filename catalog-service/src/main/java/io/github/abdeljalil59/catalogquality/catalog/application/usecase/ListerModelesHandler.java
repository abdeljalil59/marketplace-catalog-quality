package io.github.abdeljalil59.catalogquality.catalog.application.usecase;

import io.github.abdeljalil59.catalogquality.catalog.application.port.in.ListerModeles;
import io.github.abdeljalil59.catalogquality.catalog.application.port.out.ModeleLectureRepository;
import io.github.abdeljalil59.catalogquality.catalog.application.query.ModeleResume;
import java.util.List;

public class ListerModelesHandler implements ListerModeles {

    private static final int TAILLE_MAXIMALE = 100;

    private final ModeleLectureRepository lecture;

    public ListerModelesHandler(ModeleLectureRepository lecture) {
        this.lecture = lecture;
    }

    @Override
    public List<ModeleResume> lister(String categorie, String vendeur, int page, int taille) {
        return lecture.lister(
                nettoyer(categorie),
                nettoyer(vendeur),
                Math.max(page, 0),
                Math.min(Math.max(taille, 1), TAILLE_MAXIMALE));
    }

    private static String nettoyer(String filtre) {
        return filtre == null || filtre.isBlank() ? null : filtre.strip();
    }
}