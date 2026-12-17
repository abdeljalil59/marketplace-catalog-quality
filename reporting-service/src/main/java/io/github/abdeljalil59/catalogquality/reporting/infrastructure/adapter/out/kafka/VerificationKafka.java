package io.github.abdeljalil59.catalogquality.reporting.infrastructure.adapter.out.kafka;

import io.github.abdeljalil59.catalogquality.reporting.infrastructure.health.SanteDependance;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import org.apache.kafka.clients.admin.Admin;
import org.apache.kafka.clients.admin.AdminClientConfig;

public class VerificationKafka implements SanteDependance.Verification {

    private static final int DELAI_MS = 3_000;

    private final String serveurs;

    public VerificationKafka(String serveurs) {
        this.serveurs = serveurs;
    }

    @Override
    public Map<String, Object> verifier() throws Exception {
        Map<String, Object> configuration = Map.of(
                AdminClientConfig.BOOTSTRAP_SERVERS_CONFIG, serveurs,
                AdminClientConfig.REQUEST_TIMEOUT_MS_CONFIG, DELAI_MS,
                AdminClientConfig.DEFAULT_API_TIMEOUT_MS_CONFIG, DELAI_MS);
        try (Admin admin = Admin.create(configuration)) {
            int noeuds = admin.describeCluster().nodes().get(DELAI_MS, TimeUnit.MILLISECONDS).size();
            return Map.of("noeuds", noeuds);
        }
    }
}