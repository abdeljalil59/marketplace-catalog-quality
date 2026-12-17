package io.github.abdeljalil59.catalogquality.reporting.infrastructure.config;

import com.google.cloud.bigquery.BigQuery;
import io.github.abdeljalil59.catalogquality.reporting.application.port.in.ConsulterMessagesEnAttente;
import io.github.abdeljalil59.catalogquality.reporting.infrastructure.adapter.out.bigquery.VerificationBigQuery;
import io.github.abdeljalil59.catalogquality.reporting.infrastructure.adapter.out.kafka.VerificationKafka;
import io.github.abdeljalil59.catalogquality.reporting.infrastructure.health.SanteDependance;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.health.contributor.HealthIndicator;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class ConfigurationSante {

    @Bean
    public HealthIndicator bigQueryHealthIndicator(
            BigQuery bigQuery, @Value("${reporting.bigquery.dataset}") String dataset) {
        return new SanteDependance(new VerificationBigQuery(bigQuery, dataset));
    }

    @Bean
    public HealthIndicator kafkaHealthIndicator(
            @Value("${reporting.kafka.bootstrap-servers}") String serveurs) {
        return new SanteDependance(new VerificationKafka(serveurs));
    }

    @Bean
    public HealthIndicator dltHealthIndicator(ConsulterMessagesEnAttente consulter) {
        return new SanteDependance(() -> Map.of("enAttente", consulter.executer()));
    }
}