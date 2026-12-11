package io.github.abdeljalil59.catalogquality.catalog.infrastructure.config;

import io.github.abdeljalil59.catalogquality.catalog.infrastructure.adapter.out.kafka.PublicateurKafka;
import io.github.abdeljalil59.catalogquality.catalog.infrastructure.adapter.out.mongo.OutboxPlanificateur;
import io.github.abdeljalil59.catalogquality.catalog.infrastructure.adapter.out.mongo.OutboxRelais;
import io.github.abdeljalil59.catalogquality.catalog.infrastructure.adapter.out.mongo.PublicateurMessages;
import java.util.Map;
import org.apache.kafka.clients.producer.KafkaProducer;
import org.apache.kafka.clients.producer.Producer;
import org.apache.kafka.clients.producer.ProducerConfig;
import org.apache.kafka.common.serialization.StringSerializer;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.scheduling.annotation.EnableScheduling;

@Configuration
@EnableScheduling
public class ConfigurationOutbox {

    @Bean(destroyMethod = "close")
    public Producer<String, String> producteurKafka(
            @Value("${catalog.kafka.bootstrap-servers}") String serveurs) {
        return new KafkaProducer<>(Map.<String, Object>of(
                ProducerConfig.BOOTSTRAP_SERVERS_CONFIG, serveurs,
                ProducerConfig.KEY_SERIALIZER_CLASS_CONFIG, StringSerializer.class.getName(),
                ProducerConfig.VALUE_SERIALIZER_CLASS_CONFIG, StringSerializer.class.getName(),
                ProducerConfig.ACKS_CONFIG, "all",
                ProducerConfig.MAX_BLOCK_MS_CONFIG, 5000));
    }

    @Bean
    public PublicateurMessages publicateurMessages(
            Producer<String, String> producteur,
            @Value("${catalog.kafka.topic}") String topic) {
        return new PublicateurKafka(producteur, topic);
    }

    @Bean
    public OutboxRelais outboxRelais(MongoTemplate mongoTemplate, PublicateurMessages publicateur) {
        return new OutboxRelais(mongoTemplate, publicateur);
    }

    @Bean
    public OutboxPlanificateur outboxPlanificateur(OutboxRelais relais) {
        return new OutboxPlanificateur(relais::relayer);
    }
}