package io.github.abdeljalil59.catalogquality.reporting.infrastructure.config;

import io.github.abdeljalil59.catalogquality.reporting.application.ConsulterMessagesEnAttenteHandler;
import io.github.abdeljalil59.catalogquality.reporting.application.RejouerMessagesEnEchecHandler;
import io.github.abdeljalil59.catalogquality.reporting.application.port.in.ConsulterMessagesEnAttente;
import io.github.abdeljalil59.catalogquality.reporting.application.port.in.RejouerMessagesEnEchec;
import io.github.abdeljalil59.catalogquality.reporting.application.port.out.RejeuDeLaDlt;
import io.github.abdeljalil59.catalogquality.reporting.application.port.out.SurveillanceDlt;
import io.github.abdeljalil59.catalogquality.reporting.infrastructure.adapter.out.kafka.RejeuDeLaDltKafka;
import io.github.abdeljalil59.catalogquality.reporting.infrastructure.adapter.out.kafka.SurveillanceDltKafka;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class ConfigurationRejeu {

    @Bean
    public RejeuDeLaDlt rejeuDeLaDlt(
            @Value("${reporting.kafka.bootstrap-servers}") String serveurs,
            @Value("${reporting.kafka.topic}") String topic,
            @Value("${reporting.kafka.group-id}") String groupe) {
        return new RejeuDeLaDltKafka(serveurs, topic, groupe + "-rejeu");
    }

    @Bean
    public RejouerMessagesEnEchec rejouerMessagesEnEchec(RejeuDeLaDlt rejeu) {
        return new RejouerMessagesEnEchecHandler(rejeu);
    }

    @Bean
    public SurveillanceDlt surveillanceDlt(
            @Value("${reporting.kafka.bootstrap-servers}") String serveurs,
            @Value("${reporting.kafka.topic}") String topic,
            @Value("${reporting.kafka.group-id}") String groupe) {
        return new SurveillanceDltKafka(serveurs, topic, groupe + "-rejeu");
    }

    @Bean
    public ConsulterMessagesEnAttente consulterMessagesEnAttente(SurveillanceDlt surveillance) {
        return new ConsulterMessagesEnAttenteHandler(surveillance);
    }
}