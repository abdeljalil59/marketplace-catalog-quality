# Décision : CQRS dans le contexte Catalogue

## Contexte

Le modèle d'écriture (`Modele`, collection `modeles`) est conçu pour protéger les invariants, pas pour répondre à des questions de lecture (listes filtrées, statistiques).

## Décision

- **Côté écriture** : inchangé (agrégat `Modele`, cas d'usage, outbox).
- **Côté lecture** : une collection dédiée `modeles_lecture`, un document par modèle, avec les variants intégrés dans un tableau.
- **Mise à jour de la vue** : dans la même transaction MongoDB que l'écriture du modèle et de l'outbox. La vue est donc toujours cohérente avec l'écriture.

## Projection

| Événement | Effet sur `modeles_lecture` |
|---|---|
| `ModeleSoumis` | création du document (nom, catégorie, vendeur, attributs, axes, variants vides) |
| `VariantAjoute` | ajout de la combinaison au tableau `variants` avec `$addToSet` |

`$addToSet` rend la projection idempotente : un même variant n'est jamais ajouté deux fois.

## Conséquences

- La lecture n'a aucune dépendance vers l'agrégat `Modele`.
- La vue est reconstructible à tout moment en rejouant les événements.
- Alternative écartée pour l'instant : projection asynchrone depuis Kafka (cohérence à terme). Les requêtes de lecture ne changeraient pas.
- Limite : écriture et lecture partagent le même service et la même base.


## Compteur de variants

La vue garde un compteur `nombreDeVariants`, incrémenté seulement quand le variant vient réellement d'être ajouté au tableau (`$addToSet` signale alors une modification). Les listes et statistiques lisent ce compteur sans toucher aux tableaux.

## Index de la vue

- `(categorie, vendeur)` : filtre par catégorie, ou par catégorie et vendeur.
- `vendeur` : filtre par vendeur seul.