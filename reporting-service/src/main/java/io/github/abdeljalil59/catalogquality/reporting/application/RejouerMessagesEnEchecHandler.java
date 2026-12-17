package io.github.abdeljalil59.catalogquality.reporting.application;

import io.github.abdeljalil59.catalogquality.reporting.application.port.in.RejouerMessagesEnEchec;
import io.github.abdeljalil59.catalogquality.reporting.application.port.out.RejeuDeLaDlt;
import java.util.concurrent.atomic.AtomicBoolean;

public class RejouerMessagesEnEchecHandler implements RejouerMessagesEnEchec {

    private final RejeuDeLaDlt rejeu;
    private final AtomicBoolean enCours = new AtomicBoolean(false);

    public RejouerMessagesEnEchecHandler(RejeuDeLaDlt rejeu) {
        this.rejeu = rejeu;
    }

    @Override
    public int executer() {
        if (!enCours.compareAndSet(false, true)) {
            throw new RejeuDejaEnCours();
        }
        try {
            return rejeu.rejouer();
        } finally {
            enCours.set(false);
        }
    }
}