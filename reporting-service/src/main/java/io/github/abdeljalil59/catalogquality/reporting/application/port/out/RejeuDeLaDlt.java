package io.github.abdeljalil59.catalogquality.reporting.application.port.out;

public interface RejeuDeLaDlt {

    /**
     * Renvoie les messages morts vers leur file d'origine et donne le nombre de messages rejoués.
     */
    int rejouer();
}