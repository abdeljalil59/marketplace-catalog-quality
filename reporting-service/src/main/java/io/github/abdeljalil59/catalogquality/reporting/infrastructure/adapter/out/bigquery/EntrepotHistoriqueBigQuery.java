package io.github.abdeljalil59.catalogquality.reporting.infrastructure.adapter.out.bigquery;

import com.google.cloud.bigquery.BigQuery;
import com.google.cloud.bigquery.DatasetInfo;
import com.google.cloud.bigquery.Field;
import com.google.cloud.bigquery.FieldValueList;
import com.google.cloud.bigquery.InsertAllRequest;
import com.google.cloud.bigquery.InsertAllResponse;
import com.google.cloud.bigquery.QueryJobConfiguration;
import com.google.cloud.bigquery.QueryParameterValue;
import com.google.cloud.bigquery.Schema;
import com.google.cloud.bigquery.StandardSQLTypeName;
import com.google.cloud.bigquery.StandardTableDefinition;
import com.google.cloud.bigquery.TableId;
import com.google.cloud.bigquery.TableInfo;
import com.google.cloud.bigquery.TableResult;
import io.github.abdeljalil59.catalogquality.reporting.application.port.out.EntrepotHistorique;
import io.github.abdeljalil59.catalogquality.reporting.domain.EvenementCatalogue;
import io.github.abdeljalil59.catalogquality.reporting.domain.EvenementCatalogue.ModeleSoumis;
import io.github.abdeljalil59.catalogquality.reporting.domain.EvenementCatalogue.VariantAjoute;
import io.github.abdeljalil59.catalogquality.reporting.domain.StatistiquesCatalogue;

import java.util.HashMap;
import java.util.Map;

public class EntrepotHistoriqueBigQuery implements EntrepotHistorique {

    private static final String MODELE_SOUMIS = "MODELE_SOUMIS";
    private static final String VARIANT_AJOUTE = "VARIANT_AJOUTE";

    private static final Schema SCHEMA = Schema.of(
            Field.of("evenement_id", StandardSQLTypeName.STRING),
            Field.of("type", StandardSQLTypeName.STRING),
            Field.of("modele_id", StandardSQLTypeName.STRING),
            Field.of("survenu_le", StandardSQLTypeName.TIMESTAMP),
            Field.of("nom", StandardSQLTypeName.STRING),
            Field.of("categorie", StandardSQLTypeName.STRING),
            Field.of("vendeur", StandardSQLTypeName.STRING));

    private final BigQuery bigQuery;
    private final TableId tableId;
    private final String tableSql;

    public EntrepotHistoriqueBigQuery(BigQuery bigQuery, String dataset, String table) {
        this.bigQuery = bigQuery;
        this.tableId = TableId.of(dataset, table);
        this.tableSql = "`" + bigQuery.getOptions().getProjectId() + "." + dataset + "." + table + "`";
    }

    public void initialiser() {
        if (bigQuery.getDataset(tableId.getDataset()) == null) {
            bigQuery.create(DatasetInfo.newBuilder(tableId.getDataset()).build());
        }
        if (bigQuery.getTable(tableId) == null) {
            bigQuery.create(TableInfo.of(tableId, StandardTableDefinition.of(SCHEMA)));
        }
    }

    @Override
    public boolean contient(String evenementId) {
        QueryJobConfiguration requete = QueryJobConfiguration
                .newBuilder("SELECT COUNT(*) AS n FROM " + tableSql + " WHERE evenement_id = @id")
                .addNamedParameter("id", QueryParameterValue.string(evenementId))
                .build();
        for (FieldValueList ligne : interroger(requete).iterateAll()) {
            return ligne.get("n").getLongValue() > 0;
        }
        return false;
    }

    @Override
    public void ajouter(EvenementCatalogue evenement) {
        Map<String, Object> ligne = new HashMap<>();
        ligne.put("evenement_id", evenement.evenementId());
        ligne.put("modele_id", evenement.modeleId().toString());
        ligne.put("survenu_le", evenement.survenuLe().toString());
        switch (evenement) {
            case ModeleSoumis modele -> {
                ligne.put("type", MODELE_SOUMIS);
                ligne.put("nom", modele.nom());
                ligne.put("categorie", modele.categorie());
                ligne.put("vendeur", modele.vendeur());
            }
            case VariantAjoute variant -> ligne.put("type", VARIANT_AJOUTE);
        }
        InsertAllResponse reponse = bigQuery.insertAll(
                InsertAllRequest.newBuilder(tableId).addRow(evenement.evenementId(), ligne).build());
        if (reponse.hasErrors()) {
            throw new IllegalStateException("BigQuery a refuse l'insertion : " + reponse.getInsertErrors());
        }
    }

    @Override
    public StatistiquesCatalogue statistiques() {
        return new StatistiquesCatalogue(
                compterPar("categorie"),
                compterPar("vendeur"),
                compterVariants());
    }

    private Map<String, Long> compterPar(String colonne) {
        QueryJobConfiguration requete = QueryJobConfiguration
                .newBuilder("SELECT " + colonne + " AS cle, COUNT(*) AS n FROM " + tableSql
                        + " WHERE type = '" + MODELE_SOUMIS + "' GROUP BY " + colonne)
                .build();
        Map<String, Long> comptes = new HashMap<>();
        for (FieldValueList ligne : interroger(requete).iterateAll()) {
            comptes.put(ligne.get("cle").getStringValue(), ligne.get("n").getLongValue());
        }
        return comptes;
    }

    private long compterVariants() {
        QueryJobConfiguration requete = QueryJobConfiguration
                .newBuilder("SELECT COUNT(*) AS n FROM " + tableSql + " WHERE type = '" + VARIANT_AJOUTE + "'")
                .build();
        for (FieldValueList ligne : interroger(requete).iterateAll()) {
            return ligne.get("n").getLongValue();
        }
        return 0;
    }

    private TableResult interroger(QueryJobConfiguration requete) {
        try {
            return bigQuery.query(requete);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Requete BigQuery interrompue", e);
        }
    }
}