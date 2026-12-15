package io.github.abdeljalil59.catalogquality.notification.infrastructure.adapter.in.kafka;

import java.util.HashMap;
import java.util.Map;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.producer.ProducerConfig;
import org.apache.kafka.common.TopicPartition;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.apache.kafka.common.serialization.StringSerializer;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.annotation.EnableKafka;
import org.springframework.kafka.config.ConcurrentKafkaListenerContainerFactory;
import org.springframework.kafka.core.ConsumerFactory;
import org.springframework.kafka.core.DefaultKafkaConsumerFactory;
import org.springframework.kafka.core.DefaultKafkaProducerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.core.ProducerFactory;
import org.springframework.kafka.listener.DeadLetterPublishingRecoverer;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.kafka.support.ExponentialBackOffWithMaxRetries;

@Configuration
@EnableKafka
public class ConfigurationConsommateurKafka {

    @Bean
    public ConsumerFactory<String, String> consumerFactory(
            @Value("${notification.kafka.bootstrap-servers}") String serveurs) {
        Map<String, Object> proprietes = new HashMap<>();
        proprietes.put(ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG, serveurs);
        proprietes.put(ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class);
        proprietes.put(ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class);
        proprietes.put(ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "earliest");
        return new DefaultKafkaConsumerFactory<>(proprietes);
    }

    @Bean
    public ProducerFactory<String, String> producerFactory(
            @Value("${notification.kafka.bootstrap-servers}") String serveurs) {
        Map<String, Object> proprietes = new HashMap<>();
        proprietes.put(ProducerConfig.BOOTSTRAP_SERVERS_CONFIG, serveurs);
        proprietes.put(ProducerConfig.KEY_SERIALIZER_CLASS_CONFIG, StringSerializer.class);
        proprietes.put(ProducerConfig.VALUE_SERIALIZER_CLASS_CONFIG, StringSerializer.class);
        proprietes.put(ProducerConfig.ACKS_CONFIG, "all");
        return new DefaultKafkaProducerFactory<>(proprietes);
    }

    @Bean
    public KafkaTemplate<String, String> kafkaTemplate(ProducerFactory<String, String> producerFactory) {
        return new KafkaTemplate<>(producerFactory);
    }

    @Bean
    public DefaultErrorHandler gestionDesErreurs(KafkaTemplate<String, String> kafkaTemplate) {
        DeadLetterPublishingRecoverer messagesMorts = new DeadLetterPublishingRecoverer(
                kafkaTemplate,
                (enregistrement, erreur) ->
                        new TopicPartition(enregistrement.topic() + ".DLT", enregistrement.partition()));

        ExponentialBackOffWithMaxRetries attente = new ExponentialBackOffWithMaxRetries(3);
        attente.setInitialInterval(1000L);
        attente.setMultiplier(2.0);
        attente.setMaxInterval(10000L);

        DefaultErrorHandler gestionnaire = new DefaultErrorHandler(messagesMorts, attente);
        gestionnaire.addNotRetryableExceptions(MessageIllisible.class);
        return gestionnaire;
    }

    @Bean
    public ConcurrentKafkaListenerContainerFactory<String, String> kafkaListenerContainerFactory(
            ConsumerFactory<String, String> consumerFactory, DefaultErrorHandler gestionDesErreurs) {
        ConcurrentKafkaListenerContainerFactory<String, String> usine =
                new ConcurrentKafkaListenerContainerFactory<>();
        usine.setConsumerFactory(consumerFactory);
        usine.setCommonErrorHandler(gestionDesErreurs);
        return usine;
    }
}