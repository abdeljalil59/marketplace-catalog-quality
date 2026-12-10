package io.github.abdeljalil59.catalogquality.catalog.application.port.in;

import java.util.UUID;

public interface SoumettreModele {

    UUID executer(SoumettreModeleCommande commande);
}