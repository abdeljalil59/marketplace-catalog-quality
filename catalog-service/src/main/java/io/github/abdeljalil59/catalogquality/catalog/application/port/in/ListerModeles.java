package io.github.abdeljalil59.catalogquality.catalog.application.port.in;

import io.github.abdeljalil59.catalogquality.catalog.application.query.ModeleResume;
import java.util.List;

public interface ListerModeles {

    List<ModeleResume> lister(String categorie, String vendeur, int page, int taille);
}