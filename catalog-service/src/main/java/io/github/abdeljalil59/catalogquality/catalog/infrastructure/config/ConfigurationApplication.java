package io.github.abdeljalil59.catalogquality.catalog.infrastructure.config;

import io.github.abdeljalil59.catalogquality.catalog.application.port.in.AjouterVariant;
import io.github.abdeljalil59.catalogquality.catalog.application.port.in.SoumettreModele;
import io.github.abdeljalil59.catalogquality.catalog.application.port.out.ModeleRepository;
import io.github.abdeljalil59.catalogquality.catalog.application.usecase.AjouterVariantHandler;
import io.github.abdeljalil59.catalogquality.catalog.application.usecase.SoumettreModeleHandler;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class ConfigurationApplication {

    @Bean
    public SoumettreModele soumettreModele(ModeleRepository repository) {
        return new SoumettreModeleHandler(repository);
    }

    @Bean
    public AjouterVariant ajouterVariant(ModeleRepository repository) {
        return new AjouterVariantHandler(repository);
    }
}