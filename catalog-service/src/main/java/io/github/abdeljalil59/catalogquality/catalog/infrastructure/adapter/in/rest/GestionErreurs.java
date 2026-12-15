package io.github.abdeljalil59.catalogquality.catalog.infrastructure.adapter.in.rest;

import io.github.abdeljalil59.catalogquality.catalog.application.ModeleIntrouvable;
import io.github.abdeljalil59.catalogquality.catalog.domain.InvariantViole;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class GestionErreurs {

    @ExceptionHandler(ModeleIntrouvable.class)
    public ResponseEntity<ErreurReponse> modeleIntrouvable(ModeleIntrouvable erreur) {
        return ResponseEntity.status(404).body(new ErreurReponse(erreur.getMessage()));
    }

    @ExceptionHandler(InvariantViole.class)
    public ResponseEntity<ErreurReponse> invariantViole(InvariantViole erreur) {
        return ResponseEntity.status(422).body(new ErreurReponse(erreur.getMessage()));
    }
}