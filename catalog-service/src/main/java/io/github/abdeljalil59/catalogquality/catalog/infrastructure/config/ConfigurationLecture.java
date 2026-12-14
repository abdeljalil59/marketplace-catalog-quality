package io.github.abdeljalil59.catalogquality.catalog.infrastructure.config;

import io.github.abdeljalil59.catalogquality.catalog.application.port.in.ConsulterDetailModele;
import io.github.abdeljalil59.catalogquality.catalog.application.port.in.ConsulterStatistiques;
import io.github.abdeljalil59.catalogquality.catalog.application.port.in.ListerModeles;
import io.github.abdeljalil59.catalogquality.catalog.application.port.out.ModeleLectureRepository;
import io.github.abdeljalil59.catalogquality.catalog.application.usecase.ListerModelesHandler;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class ConfigurationLecture {

    @Bean
    public ListerModeles listerModeles(ModeleLectureRepository lecture) {
        return new ListerModelesHandler(lecture);
    }

    @Bean
    public ConsulterDetailModele consulterDetailModele(ModeleLectureRepository lecture) {
        return lecture::trouverDetail;
    }

    @Bean
    public ConsulterStatistiques consulterStatistiques(ModeleLectureRepository lecture) {
        return lecture::statistiquesParCategorie;
    }
}