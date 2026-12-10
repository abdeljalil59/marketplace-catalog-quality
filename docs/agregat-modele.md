# Agrégat Modele : commandes, règles et événements

Le `Modele` est la racine de l'agrégat. Il contient ses `Variant`. Toute modification passe par lui.

## Commandes

Toutes les commandes sauf « Soumettre » agissent sur un modèle existant : elles ont besoin de son **identifiant**.

| Commande | Ce qu'il faut fournir | Règle vérifiée (refus si violée) | Événement |
| --- | --- | --- | --- |
| Soumettre un modèle | Nom, catégorie, attributs, vendeur, axes | Le nom n'est pas vide | `ModeleSoumis` |
| Ajouter un variant | Identifiant du modèle, une valeur par axe | Pas de combinaison en double ; une valeur pour chaque axe | `VariantAjoute` |
| Classer un modèle | Identifiant du modèle, catégorie | La catégorie existe | `ModeleClasse` |
| Corriger un modèle | Identifiant du modèle, nom et attributs modifiés | Le nom n'est pas vide | `ModeleCorrige` |
| Publier un modèle | Identifiant du modèle | Le modèle est conforme | `ModelePublie` |

## Ce que l'agrégat ne vérifie pas

- **Les attributs obligatoires d'une catégorie :** c'est une règle de conformité. Le modèle est accepté, puis le contexte Qualité le vérifie et signale le problème (`NonConformiteDetectee`).
- **Le fait qu'un variant n'existe pas sans son modèle :** la structure le garantit, on ne crée un variant qu'à travers son modèle.

## Tests à écrire à l'étape 2

Chaque règle donne un test de refus, chaque événement un test de réussite. Exemples :

- soumettre un modèle avec un nom vide est refusé ;
- ajouter un variant dont la combinaison existe déjà est refusé ;
- ajouter un variant sans valeur pour un axe est refusé ;
- ajouter un variant valide produit `VariantAjoute` ;
- publier un modèle non conforme est refusé ;
- publier un modèle conforme produit `ModelePublie`.