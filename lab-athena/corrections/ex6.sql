SELECT m.aggregateId AS modele, m.data.nom AS nom
FROM evenement m
LEFT JOIN evenement v ON v.aggregateId = m.aggregateId AND v.type = 'VariantAjoute'
WHERE m.type = 'ModeleSoumis' AND v.eventId IS NULL
ORDER BY modele
