SELECT m.aggregateId AS modele, m.data.nom AS nom, COUNT(v.eventId) AS nb_variants
FROM evenement m
LEFT JOIN evenement v ON v.aggregateId = m.aggregateId AND v.type = 'VariantAjoute'
WHERE m.type = 'ModeleSoumis'
GROUP BY m.aggregateId, m.data.nom
ORDER BY nb_variants DESC, modele
