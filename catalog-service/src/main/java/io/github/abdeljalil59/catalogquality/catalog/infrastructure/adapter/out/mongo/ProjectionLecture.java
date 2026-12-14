package io.github.abdeljalil59.catalogquality.catalog.infrastructure.adapter.out.mongo;

import com.mongodb.client.result.UpdateResult;
import io.github.abdeljalil59.catalogquality.catalog.domain.EvenementDomaine;
import io.github.abdeljalil59.catalogquality.catalog.domain.ModeleSoumis;
import io.github.abdeljalil59.catalogquality.catalog.domain.VariantAjoute;
import java.util.List;
import java.util.UUID;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;

public class ProjectionLecture {

    private final MongoTemplate mongoTemplate;

    public ProjectionLecture(MongoTemplate mongoTemplate) {
        this.mongoTemplate = mongoTemplate;
    }

    public void appliquer(EvenementDomaine evenement) {
        switch (evenement) {
            case ModeleSoumis soumis -> mongoTemplate.upsert(
                    parIdentifiant(soumis.modeleId()),
                    new Update()
                            .setOnInsert("nom", soumis.nom())
                            .setOnInsert("categorie", soumis.categorie())
                            .setOnInsert("vendeur", soumis.vendeur())
                            .setOnInsert("attributs", soumis.attributs())
                            .setOnInsert("axes", List.copyOf(soumis.axes()))
                            .setOnInsert("variants", List.of())
                            .setOnInsert("nombreDeVariants", 0),
                    ModeleLectureDocument.class);
            case VariantAjoute ajoute -> {
                UpdateResult ajout = mongoTemplate.updateFirst(
                        parIdentifiant(ajoute.modeleId()),
                        new Update().addToSet("variants", ajoute.valeursParAxe()),
                        ModeleLectureDocument.class);
                if (ajout.getModifiedCount() > 0) {
                    mongoTemplate.updateFirst(
                            parIdentifiant(ajoute.modeleId()),
                            new Update().inc("nombreDeVariants", 1),
                            ModeleLectureDocument.class);
                }
            }
        }
    }

    private static Query parIdentifiant(UUID modeleId) {
        return new Query(Criteria.where("_id").is(modeleId.toString()));
    }
}