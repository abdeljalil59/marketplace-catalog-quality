\# Décision : variants embarqués dans le document Modele



Nous embarquons les variants dans le document MongoDB du modèle, car un variant n'a pas d'existence indépendante : il appartient à un seul modèle et son cycle de vie dépend de celui-ci.



Cette organisation permet de charger et de sauvegarder l'agrégat `Modele` en une seule opération atomique, et facilite la vérification de l'invariant qui interdit deux combinaisons de valeurs identiques au sein d'un même modèle.

