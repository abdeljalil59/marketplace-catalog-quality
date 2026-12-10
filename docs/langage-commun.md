# Étape 0 : cadrage du projet Catalog Quality (microservices, hexagonal)

Dec 9, 2026 · @Robert

## Hypothèses retenues

Tu n'as pas encore tranché les cinq points ouverts, donc je pars sur les choix ci-dessous. Chacun se corrige en une phrase si tu vois les choses autrement.

- **Dépôt :** un monorepo `marketplace-catalog-quality`, un dossier par service, un module Maven parent.
- **Projet Kafka existant :** laissé de côté. On repart d'un domaine propre, sans reprendre son code.
- **GCP :** pas de BigQuery avant l'étape 9. On ouvrira alors le sandbox gratuit.
- **Front Vue.js :** en dernier, une fois que les API REST sont stables.
- **Calendrier :** le projet est indépendant du 16/12. Avant cette date, la priorité reste les fiches de révision ; l'étape 1 peut démarrer en parallèle.
- **Versions :** Java 25 (LTS, ton choix). Spring Boot 3.5.5 et 4.0.0 sont annoncés compatibles avec Java 25. Version exacte de Spring Boot à confirmer à l'étape 3.
- **Construction :** Maven, packages par couche et un test ArchUnit qui fait respecter la règle de dépendance hexagonale (plutôt que des modules Maven séparés, plus lourds à ce stade).

## Langage commun et règles du domaine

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

## Domaine et services

Le projet compte quatre services backend et un front, un contexte métier par service. Les contextes viennent de l'atelier DDD : Catalogue (modèles et variants), Qualité (conformité), Communication vendeur et Reporting. Le contexte Ventes est hors périmètre.

| Service | Contexte | Responsabilité | Base | Agrégats principaux |
| --- | --- | --- | --- | --- |
| `catalog-service` | Catalogue | Soumission, classification et description des modèles, gestion de leurs variants, publication | MongoDB | `Modele` (racine) avec ses `Variant`, `Categorie` |
| `quality-service` | Qualité | Règles de conformité, vérification, non-conformités et leur résolution | PostgreSQL | `RegleConformite`, `NonConformite` |
| `notification-service` | Communication vendeur | Alertes aux vendeurs par webhooks, avec rejeu en cas d'échec | PostgreSQL | `Abonnement`, `Livraison` |
| `reporting-service` | Reporting | Indicateurs de qualité du catalogue | BigQuery | (projection de lecture) |
| `seller-portal` | (aucun) | Interface vendeur | (Vue.js) | (aucun) |

**Pourquoi ces choix de bases**

- **MongoDB pour le catalogue :** les attributs d'un modèle varient selon sa catégorie, et un modèle se lit et s'écrit avec ses variants comme un seul document, ce qui colle à l'agrégat.
- **PostgreSQL pour la qualité et les notifications :** règles, statuts et workflow de traitement, avec contraintes d'intégrité.
- **BigQuery pour le reporting :** analyse sur gros volumes, jamais en base de l'application.

**Exemple de règle métier pour fixer les idées.** Un modèle est conforme s'il a une catégorie, une description d'au moins une longueur minimale, au moins une image et tous les attributs obligatoires de sa catégorie. Sinon `quality-service` ouvre une non-conformité, que le vendeur doit corriger avant un délai.

## Événements Kafka

Les services ne s'appellent pas en REST entre eux : ils échangent des événements de domaine, publiés après chaque changement d'état. Chaque événement porte un identifiant unique et un numéro de version, ce qui rend les consommateurs idempotents.

| Événement | Producteur | Consommateurs | Effet |
| --- | --- | --- | --- |
| `ModeleSoumis` | `catalog-service` | `quality-service`, `reporting-service` | Lance la vérification de conformité |
| `ModeleClasse` | `catalog-service` | `quality-service`, `reporting-service` | Applique les règles de la catégorie |
| `VariantAjoute` | `catalog-service` | `quality-service`, `reporting-service` | Revérifie la conformité du modèle |
| `ModeleCorrige` | `catalog-service` | `quality-service`, `reporting-service` | Relance la vérification |
| `NonConformiteDetectee` | `quality-service` | `notification-service`, `reporting-service` | Prévient le vendeur par webhook, bloque la publication |
| `NonConformiteResolue` | `quality-service` | `notification-service`, `reporting-service` | Confirme la correction |
| `ConformiteConfirmee` | `quality-service` | `catalog-service`, `reporting-service` | Autorise la publication du modèle |
| `ModelePublie` | `catalog-service` | `reporting-service` | Le modèle entre dans le catalogue de la marketplace |

**Règles d'écriture des événements**

- On publie via une table `outbox` dans la même transaction que le changement d'état, pour ne jamais perdre ni dupliquer un événement.
- Le nom d'un événement est au passé et en langage métier.
- Un événement ne contient que ce dont les consommateurs ont besoin, pas l'agrégat entier.

## Structure hexagonale d'un service

Tous les services suivent la même arborescence, ici pour `catalog-service`. La règle unique : les dépendances pointent vers l'intérieur (infrastructure → application → domaine), jamais l'inverse.

```text
catalog-service/
  domain/                 # Java pur, aucun import Spring ni Mongo
    model/                #   Modele (racine d'agrégat), Variant, Categorie, objets-valeurs
    event/                #   ModeleSoumis, ModeleClasse, VariantAjoute, ...
    exception/            #   erreurs métier
  application/
    port/in/              #   cas d'usage : SoumettreModele, AjouterVariant, PublierModele
    port/out/             #   sortants : ModeleRepository, EventPublisher
    usecase/              #   implémentations : commands et queries séparées
  infrastructure/
    adapter/in/rest/      #   contrôleurs, DTO, mapping
    adapter/in/kafka/     #   consommateurs d'événements
    adapter/out/mongo/    #   implémentation de ModeleRepository
    adapter/out/kafka/    #   publication via outbox
    config/               #   configuration Spring (câblage)
```

**Règles que tu appliques et que je vérifie en relecture**

- `domain` n'importe rien d'autre que Java : pas de Spring, pas de Jackson, pas d'annotation de persistance.
- Le domaine se teste sans conteneur ni base : des tests unitaires rapides, écrits en TDD.
- Un cas d'usage = une classe, qui ne connaît que des ports.
- Les DTO REST et les documents Mongo sont distincts du modèle du domaine, avec un mapper explicite entre eux.
- Un test ArchUnit échoue dès qu'une dépendance va dans le mauvais sens.

## Feuille de route

On ajoute une technologie à la fois. Avant chaque étape, je te livre une fiche « à faire avant de lancer » ; après, tu m'envoies ton code et je le relis avant de passer à la suivante.

| Étape | Contenu | Technos nouvelles |
| --- | --- | --- |
| 1 | Socle : monorepo, POM parent, CI minimale, convention de branches liée à JIRA | Maven, GitHub Actions, JIRA |
| 2 | `catalog-service`, domaine seul : agrégat `Modele` avec ses `Variant`, invariants, événements | JUnit, TDD |
| 3 | `catalog-service`, application et adapters : ports, REST, MongoDB | Spring Boot, REST, MongoDB, Testcontainers |
| 4 | Publication des événements avec outbox | Kafka |
| 5 | `quality-service` : consommation, règles de conformité, non-conformités | PostgreSQL, idempotence |
| 6 | Dialogue entre contextes : vérification, puis publication après `ConformiteConfirmee` | DDD avancé (réactions entre contextes) |
| 7 | Projection de lecture de recherche séparée | CQRS complet |
| 8 | `notification-service` : webhooks avec rejeu | Webhooks, signature, retry |
| 9 | `reporting-service` : flux Kafka vers BigQuery | GCP, BigQuery |
| 10 | `seller-portal` | Vue.js |
| 11 | Finitions : observabilité, docker-compose complet | Logs, métriques |

## Fiches de révision appliquées au projet

Chaque exercice des fiches CQRS, MongoDB et BigQuery se fait dans ce code, pas dans un projet à part. Un exercice n'est validé que lorsque son code et ses tests sont dans le dépôt.

| Fiche | Exercice | Où dans le projet | Étape |
| --- | --- | --- | --- |
| CQRS | 2 : agrégat, commands, tests given / when / then | Agrégat `Modele`, commands `SoumettreModele` et `ClasserModele`, événements associés | 2 |
| CQRS | 3 : handlers de command et de query séparés | `SoumettreModeleHandler` et `RechercherModelesHandler` derrière des ports | 3 |
| CQRS | 4 : projection idempotente | Consommation de `ModeleSoumis` par `quality-service`, rejeu testé | 5 |
| CQRS | 1 : projection de lecture | Projection de lecture de recherche du catalogue | 7 |
| MongoDB | 1 : modèles aux attributs variables | Adapter Mongo de `catalog-service`, trois catégories de test | 3 |
| MongoDB | 5 : spring-data-mongodb et Testcontainers | Même adapter, test d'intégration | 3 |
| MongoDB | 4 : index composé et `explain()` | Index vendeur, catégorie, statut sur la collection des modèles | 3 |
| MongoDB | 3 : embedding ou référence | Variants embarqués dans le document `Modele`, décision documentée | 3 |
| MongoDB | 2 : agrégation par catégorie et conformité | Requête de la projection de lecture | 7 |
| BigQuery | 1 à 4 : requêtes, coût, partitionnement, `UNNEST` | Jeu de démonstration (modèles, non-conformités) généré par le projet et chargé dans le sandbox | Avant le 16/12, puis 9 |
| BigQuery | 5 : requête en Java | Adapter de `reporting-service` | 9 |

Avant le 16/12, vise les étapes 1 à 3 ; le reste des fiches se révise à l'oral avec les questions d'entretien.

## Étape 1 : le socle, à faire avant de lancer

Cette étape ne contient aucun code métier. Elle pose le terrain pour que tout le reste s'enchaîne sans friction. Coche chaque point avant de m'envoyer le résultat.

**Prérequis sur ta machine**

- [x] JDK 25 installé, `java -version` affiche la version attendue.
- [x] Maven installé, `mvn -version` fonctionne.
- [x] Docker installé et démarré (nécessaire pour Testcontainers à l'étape 3).
- [x] Git configuré, avec une clé SSH ou un jeton pour GitHub.
- [x] IDE prêt (IntelliJ, comme dans ton projet Kafka).

**Création du dépôt**

- [ ] Créer sur GitHub un dépôt vide `marketplace-catalog-quality`, avec un `.gitignore` Java et un `README.md` d'une phrase.
- [ ] Le cloner en local et créer une branche `main` protégée : tout passe par une pull request, même seul.
- [ ] Créer un projet JIRA (ou un tableau gratuit) avec un ticket par étape de la feuille de route.
- [ ] Adopter la convention de branche `feature/CQ-<numéro>-description-courte`, où `CQ` est la clé du projet JIRA.

**Squelette Maven**

- [ ] Un POM parent à la racine, packaging `pom`, qui déclare les modules (vide pour l'instant) et centralise les versions.
- [ ] Un module `catalog-service` vide, avec les trois packages `domain`, `application`, `infrastructure`.
- [ ] Un premier test (un simple test JUnit qui passe) et un test ArchUnit qui vérifie que `domain` n'importe ni Spring ni `infrastructure`.
- [ ] `mvn verify` passe en local.

**Intégration continue**

- [ ] Un workflow GitHub Actions `build.yml` qui lance `mvn verify` à chaque push et pull request.
- [ ] Le badge de statut ajouté au README.

**Ce que tu m'envoies pour relecture**

L'arborescence du dépôt, le contenu du POM parent, le POM du module, le test ArchUnit et le fichier `build.yml`, plus la sortie de `mvn verify` et l'état du workflow. Je vérifie la structure, les dépendances et la règle hexagonale, puis je te livre la fiche de l'étape 2.

**Deux points de vigilance**

- N'ajoute ni Spring Boot ni base de données dans le module à cette étape : le domaine doit rester pur dès le départ.
- Si un outil te propose un générateur de projet (Spring Initializr, par exemple), on s'en servira à l'étape 3, pas avant.
