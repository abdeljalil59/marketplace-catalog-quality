# Contexte Qualité

## Rôle

Le contexte Qualité évalue chaque modèle publié par le contexte Catalogue et dit s'il est conforme. Il ne modifie jamais le Catalogue : les deux contextes ne communiquent que par des événements.

## Ce qu'il écoute

Le topic `catalog.modeles.v1`, clé = identifiant du modèle. Chaque message est une enveloppe : `eventId`, `type`, `version`, `aggregateId`, `occurredAt`, `data`.

| Type | Effet dans le contexte Qualité |
|---|---|
| `ModeleSoumis` | crée l'évaluation du modèle |
| `VariantAjoute` | incrémente le nombre de variants et réévalue |

## Langage

- **Évaluation** : agrégat du contexte, identifié par l'identifiant du modèle. Elle garde une copie minimale du modèle (nom, attributs, nombre de variants) et la liste de ses constats.
- **Constat** : une règle de conformité violée, avec un code et un message.
- **Conforme** : une évaluation sans aucun constat.

## Règles de conformité (première version)

| Code | Règle |
|---|---|
| `NOM_TROP_COURT` | le nom contient moins de 5 caractères |
| `MARQUE_ABSENTE` | l'attribut `marque` est absent ou vide |
| `AUCUN_VARIANT` | le modèle n'a aucun variant |

Une règle violée ne refuse rien : elle produit un constat. `AUCUN_VARIANT` apparaît à la soumission et disparaît au premier variant ajouté.

## Fiabilité de la consommation

- **Idempotence** : chaque événement est traité au plus une fois, identifié par son `eventId`. Un doublon (possible, voir `decision-outbox.md`) est ignoré sans erreur.
- **Ordre** : garanti par modèle, grâce à la clé du message.
- **Événement inattendu** (par exemple `VariantAjoute` pour un modèle inconnu) : nouvelle tentative 3 fois avec une attente croissante, puis le message est envoyé dans le topic `catalog.modeles.v1.DLT` (dead letter topic) pour ne pas bloquer la suite.
- **Message illisible** : envoyé directement dans la DLT, sans nouvelle tentative.

## Hors périmètre

Les offres, les ventes, un score chiffré, la correction automatique du modèle.