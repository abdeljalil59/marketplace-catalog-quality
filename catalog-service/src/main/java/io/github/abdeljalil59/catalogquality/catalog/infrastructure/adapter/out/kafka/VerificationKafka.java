package io.github.abdeljalil59.catalogquality.catalog.infrastructure.adapter.out.kafka;

import io.github.abdeljalil59.catalogquality.catalog.infrastructure.health.SanteDependance;
import java.util.Map;
import java.util.Properties;
import java.util.concurrent.TimeUnit;
import org.apache.kafka.clients.admin.Admin;
import org.apache.kafka.clients.admin.AdminClientConfig;

public class VerificationKafka implements SanteDependance.Verification {

    private static final int DELAI_MS = 3000;

    private final String serveurs;

    public VerificationKafka(String serveurs) {
        this.serveurs = serveurs;
    }

    @Override
    public Map<String, Object> verifier() throws Exception {
        Properties proprietes = new Properties();
        proprietes.put(AdminClientConfig.BOOTSTRAP_SERVERS_CONFIG, serveurs);
        proprietes.put(AdminClientConfig.REQUEST_TIMEOUT_MS_CONFIG, DELAI_MS);
        proprietes.put(AdminClientConfig.DEFAULT_API_TIMEOUT_MS_CONFIG, DELAI_MS);
        try (Admin admin = Admin.create(proprietes)) {
            int noeuds = admin.describeCluster().nodes().get(DELAI_MS, TimeUnit.MILLISECONDS).size();
            return Map.of("noeuds", noeuds);
        }
    }
}