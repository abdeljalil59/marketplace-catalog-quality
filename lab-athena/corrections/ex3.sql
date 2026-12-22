SELECT v.nom AS vendeur, v.pays AS pays, COUNT(*) AS nb_modeles
FROM evenement e
JOIN vendeur v ON v.id = e.data.vendeur
WHERE e.type = 'ModeleSoumis'
GROUP BY v.nom, v.pays
ORDER BY nb_modeles DESC
