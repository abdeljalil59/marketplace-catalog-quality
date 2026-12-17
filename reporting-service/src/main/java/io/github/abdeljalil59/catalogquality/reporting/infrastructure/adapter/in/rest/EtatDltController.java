package io.github.abdeljalil59.catalogquality.reporting.infrastructure.adapter.in.rest;

import io.github.abdeljalil59.catalogquality.reporting.application.port.in.ConsulterMessagesEnAttente;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class EtatDltController {

    private final ConsulterMessagesEnAttente consulter;

    public EtatDltController(ConsulterMessagesEnAttente consulter) {
        this.consulter = consulter;
    }

    @GetMapping("/admin/dlt")
    public EtatDltReponse etat() {
        return new EtatDltReponse(consulter.executer());
    }

    public record EtatDltReponse(long enAttente) {
    }
}