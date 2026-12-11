package io.github.abdeljalil59.catalogquality.catalog.infrastructure.adapter.out.mongo;

import io.github.abdeljalil59.catalogquality.catalog.application.port.out.ModeleRepository;
import io.github.abdeljalil59.catalogquality.catalog.domain.Modele;
import io.github.abdeljalil59.catalogquality.catalog.domain.Variant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.stereotype.Component;

@Component
public class ModeleRepositoryMongo implements ModeleRepository {

    private final MongoTemplate mongoTemplate;

    public ModeleRepositoryMongo(MongoTemplate mongoTemplate) {
        this.mongoTemplate = mongoTemplate;
    }

    @Override
    public void sauvegarder(Modele modele) {
        mongoTemplate.save(versDocument(modele));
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
}