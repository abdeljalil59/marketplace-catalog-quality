package io.github.abdeljalil59.catalogquality.reporting.infrastructure.adapter.out.kafka;

import io.github.abdeljalil59.catalogquality.reporting.application.port.out.SurveillanceDlt;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.consumer.KafkaConsumer;
import org.apache.kafka.clients.consumer.OffsetAndMetadata;
import org.apache.kafka.common.PartitionInfo;
import org.apache.kafka.common.TopicPartition;
import org.apache.kafka.common.serialization.StringDeserializer;

public class SurveillanceDltKafka implements SurveillanceDlt {

    private final String serveurs;
    private final String topicMorts;
    private final String groupe;

    public SurveillanceDltKafka(String serveurs, String topic, String groupe) {
        this.serveurs = serveurs;
        this.topicMorts = topic + ".DLT";
        this.groupe = groupe;
    }

    @Override
    public long messagesEnAttente() {
        try (KafkaConsumer<String, String> lecteur = new KafkaConsumer<>(configurationLecteur())) {
            List<PartitionInfo> infos = lecteur.partitionsFor(topicMorts);
            if (infos == null || infos.isEmpty()) {
                return 0L;
            }
            List<TopicPartition> partitions = infos.stream()
                    .map(info -> new TopicPartition(info.topic(), info.partition()))
                    .toList();
            Map<TopicPartition, Long> fins = lecteur.endOffsets(partitions);
            Map<TopicPartition, Long> debuts = lecteur.beginningOffsets(partitions);
            Map<TopicPartition, OffsetAndMetadata> enregistrees = lecteur.committed(Set.copyOf(partitions));

            long total = 0L;
            for (TopicPartition partition : partitions) {
                OffsetAndMetadata position = enregistrees.get(partition);
                long debut = debuts.get(partition);
                long depart = position == null ? debut : Math.max(position.offset(), debut);
                total += Math.max(0L, fins.get(partition) - depart);
            }
            return total;
        }
    }

    private Map<String, Object> configurationLecteur() {
        return Map.of(
                ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG, serveurs,
                ConsumerConfig.GROUP_ID_CONFIG, groupe,
                ConsumerConfig.ENABLE_AUTO_COMMIT_CONFIG, false,
                ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class.getName(),
                ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class.getName());
    }
}