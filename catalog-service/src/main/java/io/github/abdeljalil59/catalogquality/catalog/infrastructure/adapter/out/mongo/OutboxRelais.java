package io.github.abdeljalil59.catalogquality.catalog.infrastructure.adapter.out.mongo;

import java.util.List;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;

public class OutboxRelais {

    private final MongoTemplate mongoTemplate;
    private final PublicateurMessages publicateur;

    public OutboxRelais(MongoTemplate mongoTemplate, PublicateurMessages publicateur) {
        this.mongoTemplate = mongoTemplate;
        this.publicateur = publicateur;
    }

    public int relayer() {
        List<OutboxDocument> enAttente = mongoTemplate.find(
                new Query(Criteria.where("statut").is("EN_ATTENTE"))
                        .with(Sort.by("occurredAt", "rang")),
                OutboxDocument.class);

        for (OutboxDocument evenement : enAttente) {
            publicateur.publier(evenement);
            mongoTemplate.updateFirst(
                    new Query(Criteria.where("_id").is(evenement.id())),
                    Update.update("statut", "ENVOYE"),
                    OutboxDocument.class);
        }
        return enAttente.size();
    }
}