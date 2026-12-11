package io.github.abdeljalil59.catalogquality.catalog.infrastructure.adapter.out.mongo;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;

public class OutboxRelais {

    private static final Logger LOG = LoggerFactory.getLogger(OutboxRelais.class);

    private final MongoTemplate mongoTemplate;
    private final PublicateurMessages publicateur;

    public OutboxRelais(MongoTemplate mongoTemplate, PublicateurMessages publicateur) {
        this.mongoTemplate = mongoTemplate;
        this.publicateur = publicateur;
    }

    public int relayer() {
        Set<String> clesBloquees = new HashSet<>(mongoTemplate.findDistinct(
                new Query(Criteria.where("statut").is("ECHEC")),
                "cle", OutboxDocument.class, String.class));

        List<OutboxDocument> enAttente = mongoTemplate.find(
                new Query(Criteria.where("statut").is("EN_ATTENTE"))
                        .with(Sort.by("occurredAt", "rang")),
                OutboxDocument.class);

        int publies = 0;
        for (OutboxDocument evenement : enAttente) {
            if (clesBloquees.contains(evenement.cle())) {
                continue;
            }
            try {
                publicateur.publier(evenement);
                marquer(evenement, "ENVOYE");
                publies++;
            } catch (EvenementImpubliable e) {
                marquer(evenement, "ECHEC");
                clesBloquees.add(evenement.cle());
                LOG.error("Événement {} (clé {}) impubliable, marqué ECHEC : les suivants de cette clé sont bloqués",
                        evenement.id(), evenement.cle(), e);
            }
        }
        return publies;
    }

    private void marquer(OutboxDocument evenement, String statut) {
        mongoTemplate.updateFirst(
                new Query(Criteria.where("_id").is(evenement.id())),
                Update.update("statut", statut),
                OutboxDocument.class);
    }
}