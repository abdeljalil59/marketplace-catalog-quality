package io.github.abdeljalil59.catalogquality.catalog.infrastructure.config;

import io.github.abdeljalil59.catalogquality.catalog.infrastructure.adapter.out.kafka.VerificationKafka;
import io.github.abdeljalil59.catalogquality.catalog.infrastructure.health.SanteDependance;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class ConfigurationSante {

    @Bean
    SanteDependance kafkaHealthIndicator(
            @Value("${catalog.kafka.bootstrap-servers}") String serveurs) {
        return new SanteDependance(new VerificationKafka(serveurs));
    }
}