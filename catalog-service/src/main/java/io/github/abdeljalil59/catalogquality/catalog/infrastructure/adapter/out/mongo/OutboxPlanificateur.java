package io.github.abdeljalil59.catalogquality.catalog.infrastructure.adapter.out.mongo;

import java.util.function.IntSupplier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;

public class OutboxPlanificateur {

    private static final Logger LOG = LoggerFactory.getLogger(OutboxPlanificateur.class);

    private final IntSupplier relayer;

    public OutboxPlanificateur(IntSupplier relayer) {
        this.relayer = relayer;
    }

    @Scheduled(fixedDelay = 1000)
    public void declencher() {
        try {
            int nombre = relayer.getAsInt();
            if (nombre > 0) {
                LOG.info("{} événement(s) publié(s) dans Kafka", nombre);
            }
        } catch (RuntimeException e) {
            LOG.error("Relais de l'outbox en échec, nouvel essai au prochain passage", e);
        }
    }
}