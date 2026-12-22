SELECT data.categorie AS categorie,
       COUNT(*) AS nb_modeles,
       COUNT(DISTINCT data.vendeur) AS nb_vendeurs
FROM evenement
WHERE type = 'ModeleSoumis'
GROUP BY data.categorie
ORDER BY nb_modeles DESC
