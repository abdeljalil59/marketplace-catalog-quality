package io.github.abdeljalil59.catalogquality.catalog.infrastructure.adapter.out.mongo;

import io.github.abdeljalil59.catalogquality.catalog.application.port.out.ModeleRepository;
import io.github.abdeljalil59.catalogquality.catalog.domain.EvenementDomaine;
import io.github.abdeljalil59.catalogquality.catalog.domain.Modele;
import io.github.abdeljalil59.catalogquality.catalog.domain.ModeleSoumis;
import io.github.abdeljalil59.catalogquality.catalog.domain.Variant;
import io.github.abdeljalil59.catalogquality.catalog.domain.VariantAjoute;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.IntStream;


import org.springframework.data.mongodb.MongoTransactionManager;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

@Component
public class ModeleRepositoryMongo implements ModeleRepository {

    private final MongoTemplate mongoTemplate;
    private final TransactionTemplate transaction;
    private final ProjectionLecture projection;

    public ModeleRepositoryMongo(MongoTemplate mongoTemplate) {
        this.mongoTemplate = mongoTemplate;
        this.transaction = new TransactionTemplate(
                new MongoTransactionManager(mongoTemplate.getMongoDatabaseFactory()));
        this.projection = new ProjectionLecture(mongoTemplate);
    }

    @Override
    public void sauvegarder(Modele modele) {
        ModeleDocument document = versDocument(modele);
        Instant maintenant = Instant.now();
        List<EvenementDomaine> produits = modele.evenementsProduits();
        List<OutboxDocument> evenements = IntStream.range(0, produits.size())
                .mapToObj(rang -> versOutbox(produits.get(rang), maintenant, rang))
                .toList();
        transaction.executeWithoutResult(statut -> {
            mongoTemplate.save(document);
            evenements.forEach(evenement -> mongoTemplate.insert(evenement));
            produits.forEach(projection::appliquer);
        });
    }

    @Override
    public Optional<Modele> trouverParId(UUID id) {
        ModeleDocument document = mongoTemplate.findById(id.toString(), ModeleDocument.class);
        return Optional.ofNullable(document).map(ModeleRepositoryMongo::versModele);
    }

    private static ModeleDocument versDocument(Modele modele) {
        List<VariantDocument> variants = modele.variants().stream()
                .map(variant -> new VariantDocument(variant.valeursParAxe()))
                .toList();
        return new ModeleDocument(
                modele.id().toString(),
                modele.nom(),
                modele.categorie(),
                modele.attributs(),
                modele.vendeur(),
                List.copyOf(modele.axes()),
                variants);
    }

    private static Modele versModele(ModeleDocument document) {
        List<Variant> variants = document.variants().stream()
                .map(variant -> new Variant(variant.valeurs()))
                .toList();
        return Modele.reconstituer(
                UUID.fromString(document.id()),
                document.nom(),
                document.categorie(),
                document.attributs(),
                document.vendeur(),
                document.axes(),
                variants);
    }

    private static OutboxDocument versOutbox(EvenementDomaine evenement, Instant occurredAt, int rang) {
        Map<String, Object> data = new LinkedHashMap<>();
        String type;
        UUID modeleId;
        switch (evenement) {
            case ModeleSoumis soumis -> {
                type = "ModeleSoumis";
                modeleId = soumis.modeleId();
                data.put("nom", soumis.nom());
                data.put("categorie", soumis.categorie());
                data.put("vendeur", soumis.vendeur());
                data.put("attributs", soumis.attributs());
                data.put("axes", List.copyOf(soumis.axes()));
            }
            case VariantAjoute ajoute -> {
                type = "VariantAjoute";
                modeleId = ajoute.modeleId();
                data.put("valeurs", ajoute.valeursParAxe());
            }
        }
        return new OutboxDocument(
                UUID.randomUUID().toString(), type, 1, modeleId.toString(),
                occurredAt, data, "EN_ATTENTE", rang);
    }
}