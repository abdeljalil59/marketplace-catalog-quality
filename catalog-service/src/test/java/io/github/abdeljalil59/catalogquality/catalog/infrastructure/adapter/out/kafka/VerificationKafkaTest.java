package io.github.abdeljalil59.catalogquality.catalog.infrastructure.adapter.out.kafka;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;

class VerificationKafkaTest {

    @Test
    void echoue_quand_le_broker_est_injoignable() {
        VerificationKafka verification = new VerificationKafka("localhost:1");

        assertThatThrownBy(verification::verifier).isInstanceOf(Exception.class);
    }
}