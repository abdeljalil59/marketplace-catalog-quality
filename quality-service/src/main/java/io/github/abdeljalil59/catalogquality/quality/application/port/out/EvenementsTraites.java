package io.github.abdeljalil59.catalogquality.quality.application.port.out;

public interface EvenementsTraites {

    boolean dejaTraite(String eventId);

    void marquerTraite(String eventId);
}