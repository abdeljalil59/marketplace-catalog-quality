# Langage commun et règles du domaine

Ces mots viennent de l'atelier DDD sur papier. Ils servent partout : dans les conversations, les tests, les noms de classes et d'événements.

| Mot | Sens | Exemple |
| --- | --- | --- |
| Modèle | La perceuse en général | Perceuse Bosch GSB |
| Variant | Une version précise du modèle | GSB 18 V rouge |
| Axe de variation | Ce qui distingue les variants d'un même modèle | Puissance, couleur |
| Offre | Un variant proposé par un vendeur, avec prix et stock | Hors périmètre (contexte Ventes) |
| Catégorie | L'endroit où se range le modèle ; elle détermine ses attributs obligatoires | Outillage, puis Perceuses |
| Agrégat | Le modèle et ses variants, traités comme un seul bloc | Le modèle GSB et ses quatre variants |
| Invariant | Règle toujours vraie : on refuse toute action qui la casserait | Pas deux variants identiques |

Pour éviter la confusion avec le mot « modèle », ce que les fiches CQRS appellent « modèle de lecture » s'appelle ici **projection de lecture**.

**Contextes retenus**

- **Catalogue :** modèles, variants, catégories, publication.
- **Qualité :** règles de conformité, non-conformités.
- **Communication vendeur :** prévenir le vendeur.
- **Ventes :** hors périmètre, c'est lui qui produit l'événement « offre achetée ».

**Règles retenues**

| Règle | Nature | Où |
| --- | --- | --- |
| Deux variants d'un modèle n'ont pas la même combinaison de puissance et de couleur | Invariant : on refuse | Agrégat `Modele` |
| Un variant a une valeur pour chaque axe de variation du modèle | Invariant : on refuse | Agrégat `Modele` |
| Un variant n'existe pas sans son modèle | Garantie par la structure | Agrégat `Modele` |
| Un modèle ne peut être publié que s'il est conforme | Cycle de vie : on refuse la publication | Agrégat `Modele`, selon l'avis de Qualité |
| Un modèle a tous les attributs obligatoires de sa catégorie | Règle de conformité : on accepte et on signale | Contexte Qualité |