package io.github.abdeljalil59.catalogquality.reporting.infrastructure.adapter.in.rest;

import io.github.abdeljalil59.catalogquality.reporting.application.RejeuDejaEnCours;
import io.github.abdeljalil59.catalogquality.reporting.application.port.in.RejouerMessagesEnEchec;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class RejeuDltController {

    private final RejouerMessagesEnEchec rejouer;

    public RejeuDltController(RejouerMessagesEnEchec rejouer) {
        this.rejouer = rejouer;
    }

    @PostMapping("/admin/dlt/rejouer")
    public RejeuReponse rejouer() {
        return new RejeuReponse(rejouer.executer());
    }

    @ExceptionHandler(RejeuDejaEnCours.class)
    public ResponseEntity<Map<String, String>> dejaEnCours(RejeuDejaEnCours erreur) {
        return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of("erreur", erreur.getMessage()));
    }

    public record RejeuReponse(int rejoues) {
    }
}