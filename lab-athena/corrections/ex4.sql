SELECT e.dt AS jour, v.pays AS pays, COUNT(*) AS nb_modeles
FROM evenement e
JOIN vendeur v ON v.id = e.data.vendeur
WHERE e.type = 'ModeleSoumis'
GROUP BY e.dt, v.pays
ORDER BY e.dt, v.pays
