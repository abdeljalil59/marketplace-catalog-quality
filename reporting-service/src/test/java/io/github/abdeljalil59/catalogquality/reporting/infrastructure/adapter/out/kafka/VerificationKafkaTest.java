package io.github.abdeljalil59.catalogquality.reporting.infrastructure.adapter.out.kafka;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.Map;
import org.junit.jupiter.api.Test;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.kafka.KafkaContainer;

@Testcontainers
class VerificationKafkaTest {

    @Container
    static final KafkaContainer KAFKA = new KafkaContainer("apache/kafka:4.0.0");

    @Test
    void indiqueLeNombreDeNoeudsDuCluster() throws Exception {
        VerificationKafka verification = new VerificationKafka(KAFKA.getBootstrapServers());

        Map<String, Object> details = verification.verifier();

        assertEquals(1, details.get("noeuds"));
    }

    @Test
    void leveUneErreurQuandLeClusterEstInjoignable() {
        VerificationKafka verification = new VerificationKafka("localhost:1");

        assertThrows(Exception.class, verification::verifier);
    }
}