package io.github.abdeljalil59.catalogquality.reporting.infrastructure.adapter.out.kafka;

import io.github.abdeljalil59.catalogquality.reporting.application.port.out.RejeuDeLaDlt;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.stream.Collectors;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.clients.consumer.KafkaConsumer;
import org.apache.kafka.clients.consumer.OffsetAndMetadata;
import org.apache.kafka.clients.producer.KafkaProducer;
import org.apache.kafka.clients.producer.ProducerConfig;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.apache.kafka.common.PartitionInfo;
import org.apache.kafka.common.TopicPartition;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.apache.kafka.common.serialization.StringSerializer;

public class RejeuDeLaDltKafka implements RejeuDeLaDlt {

    private static final Duration DELAI_MAXIMUM = Duration.ofSeconds(30);

    private final String serveurs;
    private final String topic;
    private final String topicMorts;
    private final String groupe;

    public RejeuDeLaDltKafka(String serveurs, String topic, String groupe) {
        this.serveurs = serveurs;
        this.topic = topic;
        this.topicMorts = topic + ".DLT";
        this.groupe = groupe;
    }

    @Override
    public int rejouer() {
        try (KafkaConsumer<String, String> lecteur = new KafkaConsumer<>(configurationLecteur());
             KafkaProducer<String, String> producteur = new KafkaProducer<>(configurationProducteur())) {

            List<TopicPartition> partitions = lesPartitionsDeLaDlt(lecteur);
            if (partitions.isEmpty()) {
                return 0;
            }
            lecteur.assign(partitions);
            Map<TopicPartition, Long> fins = lecteur.endOffsets(partitions);

            int rejoues = 0;
            long limite = System.nanoTime() + DELAI_MAXIMUM.toNanos();
            while (!toutEstLu(lecteur, partitions, fins)) {
                if (System.nanoTime() > limite) {
                    throw new IllegalStateException(
                            "Le rejeu de " + topicMorts + " dépasse " + DELAI_MAXIMUM.toSeconds() + " secondes");
                }
                for (ConsumerRecord<String, String> enregistrement : lecteur.poll(Duration.ofMillis(500))) {
                    TopicPartition partition =
                            new TopicPartition(enregistrement.topic(), enregistrement.partition());
                    if (enregistrement.offset() < fins.get(partition)) {
                        republier(producteur, enregistrement);
                        rejoues++;
                    }
                }
            }
            lecteur.commitSync(positionsAEnregistrer(fins));
            return rejoues;
        }
    }

    private List<TopicPartition> lesPartitionsDeLaDlt(KafkaConsumer<String, String> lecteur) {
        List<PartitionInfo> infos = lecteur.partitionsFor(topicMorts);
        if (infos == null) {
            return List.of();
        }
        return infos.stream().map(info -> new TopicPartition(info.topic(), info.partition())).toList();
    }

    private boolean toutEstLu(
            KafkaConsumer<String, String> lecteur, List<TopicPartition> partitions, Map<TopicPartition, Long> fins) {
        return partitions.stream().allMatch(partition -> lecteur.position(partition) >= fins.get(partition));
    }

    private void republier(KafkaProducer<String, String> producteur, ConsumerRecord<String, String> enregistrement) {
        try {
            producteur.send(new ProducerRecord<>(
                            topic, enregistrement.partition(), enregistrement.key(), enregistrement.value()))
                    .get(10, TimeUnit.SECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Rejeu interrompu", e);
        } catch (ExecutionException | TimeoutException e) {
            throw new IllegalStateException("Impossible de republier dans " + topic, e);
        }
    }

    private static Map<TopicPartition, OffsetAndMetadata> positionsAEnregistrer(Map<TopicPartition, Long> fins) {
        return fins.entrySet().stream()
                .collect(Collectors.toMap(Map.Entry::getKey, entree -> new OffsetAndMetadata(entree.getValue())));
    }

    private Map<String, Object> configurationLecteur() {
        return Map.of(
                ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG, serveurs,
                ConsumerConfig.GROUP_ID_CONFIG, groupe,
                ConsumerConfig.ENABLE_AUTO_COMMIT_CONFIG, false,
                ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "earliest",
                ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class.getName(),
                ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class.getName());
    }

    private Map<String, Object> configurationProducteur() {
        return Map.of(
                ProducerConfig.BOOTSTRAP_SERVERS_CONFIG, serveurs,
                ProducerConfig.KEY_SERIALIZER_CLASS_CONFIG, StringSerializer.class.getName(),
                ProducerConfig.VALUE_SERIALIZER_CLASS_CONFIG, StringSerializer.class.getName(),
                ProducerConfig.ACKS_CONFIG, "all");
    }
}