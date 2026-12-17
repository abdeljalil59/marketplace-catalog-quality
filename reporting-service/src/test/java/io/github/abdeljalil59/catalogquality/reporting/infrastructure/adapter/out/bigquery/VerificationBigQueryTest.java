package io.github.abdeljalil59.catalogquality.reporting.infrastructure.adapter.out.bigquery;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.google.cloud.NoCredentials;
import com.google.cloud.bigquery.BigQuery;
import com.google.cloud.bigquery.BigQueryOptions;
import com.google.cloud.bigquery.DatasetInfo;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.testcontainers.gcloud.BigQueryEmulatorContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

@Testcontainers
class VerificationBigQueryTest {

    @Container
    private static final BigQueryEmulatorContainer EMULATEUR =
            new BigQueryEmulatorContainer("ghcr.io/goccy/bigquery-emulator:0.6.5");

    private BigQuery bigQuery;

    @BeforeEach
    void preparer() {
        String url = EMULATEUR.getEmulatorHttpEndpoint();
        bigQuery = BigQueryOptions.newBuilder()
                .setProjectId(EMULATEUR.getProjectId())
                .setHost(url)
                .setLocation(url)
                .setCredentials(NoCredentials.getInstance())
                .build()
                .getService();
    }

    private static String nomDeDataset() {
        return "sante_" + UUID.randomUUID().toString().replace("-", "_");
    }

    @Test
    void indiqueLeDatasetQuandIlExiste() throws Exception {
        String dataset = nomDeDataset();
        bigQuery.create(DatasetInfo.of(dataset));

        Map<String, Object> details = new VerificationBigQuery(bigQuery, dataset).verifier();

        assertEquals(dataset, details.get("dataset"));
    }

    @Test
    void leveUneErreurQuandLeDatasetEstAbsent() {
        VerificationBigQuery verification = new VerificationBigQuery(bigQuery, nomDeDataset());

        assertThrows(IllegalStateException.class, verification::verifier);
    }
}