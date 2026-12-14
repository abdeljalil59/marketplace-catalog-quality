package io.github.abdeljalil59.catalogquality.catalog.infrastructure.adapter.out.mongo;

import io.github.abdeljalil59.catalogquality.catalog.application.port.out.ModeleLectureRepository;
import io.github.abdeljalil59.catalogquality.catalog.application.query.ModeleDetail;
import io.github.abdeljalil59.catalogquality.catalog.application.query.ModeleResume;
import io.github.abdeljalil59.catalogquality.catalog.application.query.StatistiqueCategorie;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.bson.Document;
import org.springframework.beans.factory.InitializingBean;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.aggregation.Aggregation;
import org.springframework.data.mongodb.core.aggregation.AggregationResults;
import org.springframework.data.mongodb.core.index.Index;
import org.springframework.data.mongodb.core.index.IndexOperations;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.stereotype.Component;

@Component
public class ModeleLectureMongo implements ModeleLectureRepository, InitializingBean {

    private static final String COLLECTION = "modeles_lecture";

    private final MongoTemplate mongoTemplate;

    public ModeleLectureMongo(MongoTemplate mongoTemplate) {
        this.mongoTemplate = mongoTemplate;
    }

    @Override
    public void afterPropertiesSet() {
        creerLesIndex();
    }

    public void creerLesIndex() {
        IndexOperations index = mongoTemplate.indexOps(ModeleLectureDocument.class);
        index.createIndex(new Index().on("categorie", Sort.Direction.ASC).on("vendeur", Sort.Direction.ASC));
        index.createIndex(new Index().on("vendeur", Sort.Direction.ASC));
    }

    @Override
    public List<ModeleResume> lister(String categorie, String vendeur, int page, int taille) {
        Query requete = new Query();
        if (categorie != null) {
            requete.addCriteria(Criteria.where("categorie").is(categorie));
        }
        if (vendeur != null) {
            requete.addCriteria(Criteria.where("vendeur").is(vendeur));
        }
        requete.with(Sort.by("nom")).skip((long) page * taille).limit(taille);
        requete.fields().include("nom", "categorie", "vendeur", "nombreDeVariants");
        return mongoTemplate.find(requete, ModeleLectureDocument.class).stream()
                .map(vue -> new ModeleResume(
                        UUID.fromString(vue.id()), vue.nom(), vue.categorie(), vue.vendeur(),
                        vue.nombreDeVariants()))
                .toList();
    }

    @Override
    public Optional<ModeleDetail> trouverDetail(UUID id) {
        ModeleLectureDocument vue = mongoTemplate.findById(id.toString(), ModeleLectureDocument.class);
        return Optional.ofNullable(vue).map(v -> new ModeleDetail(
                UUID.fromString(v.id()), v.nom(), v.categorie(), v.vendeur(),
                v.attributs(), v.axes(), v.variants()));
    }

    @Override
    public List<StatistiqueCategorie> statistiquesParCategorie() {
        Aggregation agregation = Aggregation.newAggregation(
                Aggregation.group("categorie")
                        .count().as("nombreDeModeles")
                        .sum("nombreDeVariants").as("nombreDeVariants"));
        AggregationResults<Document> resultats =
                mongoTemplate.aggregate(agregation, COLLECTION, Document.class);
        return resultats.getMappedResults().stream()
                .map(ligne -> new StatistiqueCategorie(
                        ligne.getString("_id"),
                        ((Number) ligne.get("nombreDeModeles")).longValue(),
                        ((Number) ligne.get("nombreDeVariants")).longValue()))
                .sorted(Comparator.comparing(StatistiqueCategorie::categorie))
                .toList();
    }
}