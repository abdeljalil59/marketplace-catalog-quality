package io.github.abdeljalil59.catalogquality.reporting.infrastructure.adapter.out.bigquery;

import com.google.cloud.bigquery.BigQuery;
import io.github.abdeljalil59.catalogquality.reporting.infrastructure.health.SanteDependance;
import java.util.Map;

public class VerificationBigQuery implements SanteDependance.Verification {

    private final BigQuery bigQuery;
    private final String dataset;

    public VerificationBigQuery(BigQuery bigQuery, String dataset) {
        this.bigQuery = bigQuery;
        this.dataset = dataset;
    }

    @Override
    public Map<String, Object> verifier() {
        if (bigQuery.getDataset(dataset) == null) {
            throw new IllegalStateException("Dataset BigQuery absent : " + dataset);
        }
        return Map.of("dataset", dataset);
    }
}