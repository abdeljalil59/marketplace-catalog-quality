SELECT data.categorie AS categorie, COUNT(*) AS nb_modeles
FROM evenement
WHERE type = 'ModeleSoumis' AND dt = '2026-12-20'
GROUP BY data.categorie
ORDER BY nb_modeles DESC
