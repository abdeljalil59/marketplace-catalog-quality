# Catalog Quality : comment ça fonctionne (mémo)

Mis à jour le 16 décembre 2026 · Robert

> Ce fichier est la référence du dépôt : il est mis à jour dans la même branche que le code qu'il décrit.

## Vue d'ensemble

Trois services travaillent ensemble et ne se parlent que par Kafka : le catalogue écrit, la qualité évalue, la notification prévient les vendeurs. Un portail Vue.js permet à un vendeur d'alimenter le catalogue depuis son navigateur. Un quatrième service, `reporting-service`, garde l'historique des événements dans BigQuery (l'émulateur en local) pour répondre à des questions statistiques.

| Service | Rôle | Base de données | État |
| --- | --- | --- | --- |
| catalog-service | Reçoit les modèles et variants des vendeurs (REST), applique les règles métier, publie les événements, répond aux requêtes de lecture | MongoDB | Complet, application Spring Boot |
| quality-service | Évalue la conformité de chaque modèle à partir des événements | PostgreSQL | Complet, application Spring Boot |
| notification-service | Prévient chaque vendeur par un webhook signé | PostgreSQL | Complet, application Spring Boot |
| reporting-service | Garde l'historique des événements du catalogue et calcule des statistiques | BigQuery (émulateur en local) | Complet, application Spring Boot avec point d'accès REST |
| seller-portal | Portail vendeur (Vue 3) : crée un produit et ses variants en appelant le catalogue | Aucune | Création de produit et de variants |

### Le trajet d'un événement

1. Un vendeur appelle `POST /modeles` (ou `POST /modeles/{id}/variants`).
2. Le catalogue vérifie les règles, puis enregistre en une seule transaction MongoDB : le modèle, l'événement dans l'outbox et la vue de lecture.
3. Un relais lit l'outbox toutes les secondes et publie l'événement dans Kafka, topic `catalog.modeles.v1`.
4. `quality-service` et `notification-service` lisent ce même topic, chacun avec son propre groupe de consommateurs : chacun reçoit donc tous les événements.
5. La qualité recalcule les constats du modèle. La notification crée une livraison et appelle l'adresse du vendeur.

```mermaid
flowchart LR
    V["Vendeur"] -->|"POST /modeles"| C["catalog-service"]
    C -->|"une transaction"| M[("MongoDB<br/>modèle + outbox + lecture")]
    C -->|"relais de l'outbox"| K{{"Kafka<br/>catalog.modeles.v1"}}
    K --> Q["quality-service"]
    K --> N["notification-service"]
    Q --> PQ[("PostgreSQL quality")]
    N --> PN[("PostgreSQL notification")]
    N -->|"webhook signé"| V
```

Le vendeur écrit dans le catalogue, les deux autres services lisent le même topic Kafka, et seule la notification rappelle le vendeur.

## Catalogue : l'écriture et l'outbox

Le catalogue est la seule source de vérité des modèles : il accepte ou refuse chaque changement, puis publie ce qui s'est passé.

### Le modèle et ses variants

- Un `Modele` est un agrégat : un nom, une catégorie, des attributs, un vendeur, des **axes** (par exemple puissance, couleur) et des **variants** (une valeur par axe).
- Les variants sont embarqués dans le modèle, dans un seul document MongoDB (voir `docs/decision-variants-embarques.md`).
- Un **invariant** est une règle dont la violation rend le changement impossible : le catalogue refuse (erreur `InvariantViole`, traduite en réponse HTTP par `GestionErreurs`). La liste exacte est dans `docs/agregat-modele.md`.
- Une règle de **conformité** est différente : le catalogue accepte le modèle, et c'est le service qualité qui signale le manque.

### Le problème que l'outbox résout

Écrire en base puis publier dans Kafka, ce sont deux opérations sur deux systèmes : l'une peut réussir et l'autre échouer, et un événement serait perdu ou publié pour rien. La solution : écrire l'événement **dans la même transaction que le modèle**, dans une collection `outbox`, et le publier ensuite.

1. `ModeleRepositoryMongo.sauvegarder` enregistre dans une seule transaction MongoDB : le modèle, ses événements dans l'outbox (avec un rang) et la vue de lecture.
2. Le relais (`OutboxRelais`, déclenché toutes les secondes par `OutboxPlanificateur`) prend les événements `EN_ATTENTE`, les publie dans Kafka, attend l'accusé de réception, puis les marque `ENVOYE`.
3. Si Kafka est en panne, la requête du vendeur réussit quand même : l'événement reste `EN_ATTENTE` et part quand Kafka revient (vérifié à la main en arrêtant le conteneur Kafka).
4. Un événement impubliable (trop gros ou non sérialisable) passe en `ECHEC` et bloque seulement les événements suivants **du même modèle** : les autres modèles continuent.

| Point | Choix |
| --- | --- |
| Ordre de publication | Par date de création, puis par rang dans la transaction |
| Garantie | Au moins une fois : un événement peut arriver deux fois, donc les consommateurs doivent être idempotents |
| Transactions MongoDB | Exigent un replica set (`rs0` dans `docker-compose.yml`, port hôte 27018) |

## CQRS : un modèle pour écrire, un autre pour lire

CQRS (*Command Query Responsibility Segregation*) sépare ce qui modifie les données de ce qui les lit, parce que les deux n'ont pas les mêmes besoins.

|  | Écrire (commande) | Lire (requête) |
| --- | --- | --- |
| Question | Ce changement est-il autorisé ? | Comment afficher vite ce qu'on veut voir ? |
| Exemple | Refuser un variant qui ne respecte pas les axes | Lister les modèles d'une catégorie avec leur nombre de variants |
| Ce qui compte | Les règles métier, la cohérence | La rapidité, une forme adaptée à l'écran |
| Dans le projet | `POST /modeles`, `POST /modeles/{id}/variants` → agrégat `Modele` → collection `modeles` | `GET /modeles…` → collection `modeles_lecture` |

### Comment les deux côtés restent d'accord

- La classe `ProjectionLecture` recopie chaque événement vers `modeles_lecture` : c'est la **projection**.
- Elle s'exécute dans la **même transaction MongoDB** que l'écriture et l'outbox : les deux collections sont toujours cohérentes entre elles.
- Un nouveau modèle crée sa vue (avec `setOnInsert`). Un variant est ajouté avec `$addToSet`, qui ne duplique pas un variant déjà présent.
- La vue garde un compteur `nombreDeVariants`, incrémenté seulement quand le variant vient réellement d'être ajouté. Les listes et statistiques lisent ce compteur sans ouvrir le tableau des variants : on paie un petit coût à l'écriture pour que la lecture soit rapide.
- Alternative notée dans `docs/decision-cqrs.md` : une projection asynchrone par Kafka (cohérence à terme, plus de pièces à faire tourner).

### Les requêtes de lecture

| Requête | Comportement |
| --- | --- |
| `GET /modeles?categorie=&vendeur=&page=&taille=` | Liste triée par nom, filtres facultatifs, page 0 par défaut, taille 20 par défaut, bornée entre 1 et 100. Une projection MongoDB ne ramène pas les variants. |
| `GET /modeles/{id}` | Détail complet d'un modèle, ou 404 s'il n'existe pas |
| `GET /modeles/statistiques` | Nombre de modèles et de variants par catégorie (agrégation `$group`) |

Deux index servent les filtres : `(categorie, vendeur)` et `vendeur`.

### Le compromis

CQRS duplique des données et ajoute du code. Il vaut le coup quand la lecture est très différente de l'écriture (listes, filtres, statistiques) ou beaucoup plus fréquente, comme dans un catalogue de marketplace. Ce n'est pas obligatoirement deux bases de données (ici, une seule base, deux collections), et ce n'est pas de l'event sourcing.

## Kafka : le contrat entre les services

Tous les événements du catalogue passent par le topic `catalog.modeles.v1`. La clé de chaque message est l'identifiant du modèle : Kafka garde donc l'ordre des messages d'un même modèle (un `ModeleSoumis` arrive toujours avant ses `VariantAjoute`).

### L'enveloppe d'un message

| Champ | Contenu |
| --- | --- |
| `eventId` | Identifiant unique de l'événement, utilisé pour détecter les doublons |
| `type` | `ModeleSoumis` ou `VariantAjoute` |
| `version` | Version du contrat (1) |
| `aggregateId` | Identifiant du modèle |
| `occurredAt` | Date de l'événement |
| `data` | Le contenu, selon le type (ci-dessous) |

| Type | Contenu de `data` |
| --- | --- |
| `ModeleSoumis` | `nom`, `categorie`, `vendeur`, `attributs`, `axes` |
| `VariantAjoute` | `valeurs` (une valeur par axe). **Pas de vendeur** : le service de notification retient lui-même « modèle → vendeur » |

### Ce que tout consommateur doit gérer

- **Doublons** : la livraison est « au moins une fois », donc le même `eventId` peut arriver deux fois. Chaque service est idempotent.
- **Message illisible** (JSON cassé, champ manquant) : inutile de réessayer, le message part tout de suite dans le topic des messages morts `catalog.modeles.v1.DLT` (DLT = *dead-letter topic*).
- **Panne temporaire** (base injoignable) : trois nouvelles tentatives après 1, 2 et 4 secondes, puis envoi dans le `.DLT`.
- **Messages morts** : un message dans le `.DLT` n'est plus traité par personne. Une fois la cause corrigée, un outil de rejeu les renvoie dans le topic d'origine (aujourd'hui seul `reporting-service` en a un, voir « Rejouer la DLT »). Le rejeu n'a de sens que si le consommateur est idempotent, ce que chaque service est déjà.

## Qualité : évaluer chaque modèle

`quality-service` ne refuse jamais rien : il évalue un modèle déjà accepté et en tire des **constats**.

| Code du constat | Quand il apparaît |
| --- | --- |
| `NOM_TROP_COURT` | Le nom a moins de 5 caractères |
| `MARQUE_ABSENTE` | L'attribut marque est absent |
| `AUCUN_VARIANT` | Le modèle n'a aucun variant |

- Les constats sont **dérivés** : on ne les stocke pas, on les recalcule à partir de l'état du modèle (`EvaluationQualite`). Corriger le nom ou ajouter un variant fait donc disparaître le constat sans autre manipulation.
- Un modèle est **conforme** quand il n'a aucun constat.
- PostgreSQL contient deux tables (Flyway) : `evaluation` (identifiant du modèle, nom, attributs en JSONB, nombre de variants) et `evenement_traite` (les `eventId` déjà vus).
- L'idempotence : un `eventId` n'est marqué « traité » qu'**après** le succès, et la sauvegarde de l'évaluation et ce marquage se font dans une même transaction (`TraiterEvenementCatalogueTransactionnel`).

## Webhooks : prévenir les vendeurs

Un webhook, c'est le catalogue qui appelle l'adresse web d'un vendeur pour lui dire qu'il s'est passé quelque chose (un modèle soumis, un variant ajouté), au lieu d'attendre que le vendeur vienne demander.

### Pourquoi pas le polling ?

|  | Polling | Webhook |
| --- | --- | --- |
| Qui appelle | Le vendeur | Nous |
| Quand | Tout le temps, même sans nouveauté | Seulement quand il se passe quelque chose |
| Délai pour savoir | Jusqu'à l'intervalle entre deux appels | Quasi immédiat |
| Coût | Beaucoup d'appels inutiles | Un appel par événement |

### Le fonctionnement dans `notification-service`

1. Le service lit un événement dans Kafka. S'il s'agit d'un `ModeleSoumis`, il retient « ce modèle appartient à ce vendeur » (table `modele_vendeur`). Pour un `VariantAjoute`, il retrouve le vendeur grâce à cette table ; si le modèle est inconnu, rien n'est diffusé.
2. Si le vendeur a un abonnement (une URL et un secret, table `abonnement`), une **livraison** est enregistrée **avant tout envoi**, avec le statut `EN_ATTENTE`. Elle est unique pour le couple (événement, vendeur).
3. Un planificateur appelle toutes les secondes le cas d'usage qui envoie les livraisons dues (50 au maximum par passage).
4. Pour chacune, on calcule la signature avec le secret du vendeur, puis on envoie un `POST` JSON à son URL.
5. Réponse `2xx` : la livraison passe en `LIVREE`. Toute autre issue : on note l'erreur et on programme une nouvelle tentative.

### Les relances

| Après l'échec n° | Nouvelle tentative dans |
| --- | --- |
| 1 | 1 minute |
| 2 | 5 minutes |
| 3 | 30 minutes |
| 4 | 2 heures |
| 5 | Abandon : la livraison passe en `ECHEC` et n'est plus retentée |

Les trois statuts d'une livraison : `EN_ATTENTE` (à faire ou à refaire), `LIVREE`, `ECHEC`. Une livraison terminée ne peut plus être modifiée.

### La signature

Chaque appel porte deux en-têtes :

- `X-Webhook-Timestamp` : l'horodatage en secondes.
- `X-Webhook-Signature` : `sha256=` suivi de l'empreinte HMAC-SHA256, en hexadécimal, de la chaîne `<horodatage>.<corps>`, calculée avec le secret du vendeur.

Ce que le vendeur doit faire pour vérifier :

1. Lire l'horodatage et le corps brut du message.
2. Recalculer l'empreinte avec son secret, de la même façon.
3. Comparer à la signature reçue, sans que le temps de comparaison révèle quoi que ce soit (`MessageDigest.isEqual` en Java).
4. Refuser un message dont l'horodatage est trop ancien, pour éviter qu'on rejoue un message intercepté (le code du vendeur décide de la durée ; quelques minutes est l'usage courant).

### Problèmes réels et réponses

| Problème | Réponse dans le code |
| --- | --- |
| Le site du vendeur est en panne | Livraison enregistrée avant l'envoi, puis relances |
| Quelqu'un se fait passer pour nous | Signature HMAC avec un secret partagé |
| Rejeu d'un vieux message | Horodatage inclus dans la signature |
| Le même événement arrive deux fois | Une seule livraison par (événement, vendeur), contrainte `UNIQUE` en base |
| Un vendeur très lent bloque tout | Délai maximal par appel, et une panne n'empêche pas les autres livraisons |
| Le vendeur nous redirige ailleurs | Les redirections ne sont pas suivies (un `302` est un échec) |

### Limites connues

- Les secrets sont stockés en clair en base : à chiffrer ou à confier à un coffre-fort pour de vrais vendeurs.
- Une seule instance du service doit envoyer les livraisons : avec plusieurs, un même envoi pourrait partir deux fois (il faudrait verrouiller les lignes avec `FOR UPDATE SKIP LOCKED`).
- L'adaptateur accepte aussi `http://` : pour de vrais vendeurs, n'accepter que `https://` et refuser les adresses internes.
- Il n'y a pas encore d'endpoint pour enregistrer un abonnement : `AbonnementRepositoryPostgres.enregistrer` est utilisé par les tests ; pour l'essai à la main, l'abonnement est inséré en SQL.

## Reporting : l'historique pour l'analyse

### À quoi sert BigQuery

BigQuery est l'entrepôt de données de Google Cloud. Il répond à un autre besoin que MongoDB ou PostgreSQL :

| | PostgreSQL / MongoDB (nos services) | BigQuery |
| --- | --- | --- |
| Usage | L'application lit et écrit une ligne à la fois, très vite | On pose des questions sur des millions de lignes : combien de produits par catégorie, par vendeur, par semaine ? |
| Écriture | Mises à jour fréquentes | On ajoute des lignes, on les modifie rarement |
| Interrogation | Par identifiant | En SQL, avec des agrégations (`COUNT`, `GROUP BY`) |

`reporting-service` sera un consommateur de plus du topic `catalog.modeles.v1`, avec son propre groupe. Chaque événement reçu deviendra une ligne d'historique, sur laquelle on pose ensuite des questions en SQL. Pour apprendre sans compte Google, on utilisera l'émulateur BigQuery de goccy (image Docker `ghcr.io/goccy/bigquery-emulator`), branché avec le client Java officiel ; passer au vrai BigQuery ne changera que la configuration. L'émulateur ne gère pas tout le SQL : on garde des requêtes simples.

### Le cœur du service (fait)

- `EvenementCatalogue` : un type fermé (*sealed*) à deux cas, `ModeleSoumis` (identifiant d'événement, modèle, date, nom, catégorie, vendeur) et `VariantAjoute` (identifiant d'événement, modèle, date). L'événement `VariantAjoute` ne porte ni vendeur ni catégorie : on ne les invente pas.
- `StatistiquesCatalogue` : nombre de modèles par catégorie, nombre de modèles par vendeur, nombre de variants. Les maps sont copiées et non modifiables.
- Cas d'usage `EnregistrerEvenementCatalogue` : un événement déjà reçu (même identifiant) n'est pas enregistré une seconde fois ; le résultat dit `NOUVEAU` ou `DEJA_ENREGISTRE`.
- Cas d'usage `ConsulterStatistiques` : lit les statistiques calculées par l'entrepôt.
- Port de sortie `EntrepotHistorique` : `contient`, `ajouter`, `statistiques`. Les tests utilisent un faux entrepôt en mémoire.

### L'adaptateur BigQuery (fait)

`EntrepotHistoriqueBigQuery` (dossier `infrastructure/adapter/out/bigquery`) implémente le port `EntrepotHistorique` avec le client Java officiel `google-cloud-bigquery`.

- **Une table, une ligne par événement** : `evenement_id`, `type` (`MODELE_SOUMIS` ou `VARIANT_AJOUTE`), `modele_id`, `survenu_le` (horodatage), `nom`, `categorie`, `vendeur`. Les trois dernières colonnes restent vides pour un variant.
- `initialiser()` crée le dataset et la table s'ils n'existent pas ; on peut l'appeler plusieurs fois.
- `ajouter` utilise l'insertion `insertAll`, avec l'identifiant de l'événement comme identifiant de ligne.
- `contient` est une requête `COUNT(*)` avec un paramètre nommé ; `statistiques` envoie trois requêtes SQL (`GROUP BY` catégorie, `GROUP BY` vendeur, nombre de variants) : c'est l'entrepôt qui calcule, pas le Java.
- **Tests** : 7 tests avec Testcontainers et l'émulateur (`ghcr.io/goccy/bigquery-emulator:0.6.5`, module `testcontainers-gcloud`). Chaque test crée sa propre table, donc aucun ne dépend d'un autre. Le client se branche sur l'émulateur en changeant l'adresse et en n'envoyant aucun identifiant (`NoCredentials`).
- Le module Testcontainers `gcloud` est marqué en incubation : son API peut changer.

### Le consommateur Kafka et l'application (fait)

- `TraducteurEvenementCatalogue` lit l'enveloppe JSON (`eventId`, `type`, `aggregateId`, `occurredAt`, `data`) et produit un `EvenementCatalogue`. La date `occurredAt` est lue comme une date ISO, avec `Z` ou un décalage horaire. Un message illisible (JSON cassé, champ manquant, type inconnu, date invalide) devient une `MessageIllisible`.
- `ListenerEvenementsCatalogue` reçoit le message sur `reporting.kafka.topic` avec le groupe `reporting.kafka.group-id` et appelle le cas d'usage `EnregistrerEvenementCatalogue`.
- `ConfigurationConsommateurKafka` reprend le modèle des autres services : 3 réessais avec une attente qui double (1 s, 2 s, 4 s, au plus 10 s), puis envoi dans `<topic>.DLT` sur la même partition ; une `MessageIllisible` n'est jamais rejouée. Le groupe lit depuis le début (`earliest`) : au premier démarrage, il relit tout l'historique du topic.
- `ConfigurationApplication` assemble le tout. Le client BigQuery se règle par la configuration : avec `reporting.bigquery.endpoint` il parle à l'émulateur sans identifiants ; sans cette propriété, il utiliserait le vrai BigQuery. La table est créée au démarrage si elle n'existe pas.
- Propriétés (`application.properties`) : `reporting.bigquery.project|endpoint|dataset|table`, `reporting.kafka.bootstrap-servers|topic|group-id`.
- **Tests** : 10 pour le traducteur, 5 pour le consommateur (message valide, ordre conservé, message illisible vers la DLT sans réessai, erreur temporaire rejouée, erreur persistante vers la DLT après 4 tentatives, avec un vrai Kafka) et 3 de bout en bout (application complète avec Kafka et l'émulateur : la table est créée, un modèle et un variant publiés apparaissent dans les statistiques, un événement publié deux fois n'est compté qu'une fois).

### Lire les statistiques en REST (fait)

- `StatistiquesController` (dossier `infrastructure/adapter/in/rest`) : un adaptateur d'entrée de plus. `GET /statistiques` appelle le port `ConsulterStatistiques` et renvoie en JSON `modelesParCategorie`, `modelesParVendeur` et `variants`. Le domaine et l'application n'ont pas changé.
- Le contrôleur renvoie directement l'objet du domaine `StatistiquesCatalogue`. Si le format de l'API doit un jour différer du domaine, on ajoutera une classe de réponse dédiée.
- L'accès est en lecture seule : un `POST /statistiques` répond 405.
- Dépendances ajoutées : `spring-boot-starter-webmvc` et, pour les tests, `spring-boot-starter-webmvc-test`. Le reporting ouvre donc un serveur web : `server.port=8081`, parce que le catalogue occupe déjà le 8080.
- **Tests** : 4 tests de contrôleur (200 en JSON, trois indicateurs présents, un seul appel du cas d'usage, 405 en écriture), sans serveur, avec `MockMvc` en mode autonome comme pour le catalogue.

### Rejouer la DLT (fait)

Un message qui échoue après ses réessais finit dans `catalog.modeles.v1.DLT` et n'est plus traité. Pour le retraiter une fois la cause corrigée :

- **Point d'accès** : `POST /admin/dlt/rejouer` (port 8081) renvoie `{"rejoues": n}`, le nombre de messages renvoyés dans le topic d'origine. Il répond 409 si un autre rejeu est déjà en cours.
- **Cas d'usage** `RejouerMessagesEnEchec` : il ne fait que déléguer au port de sortie `RejeuDeLaDlt`, mais il pose un **verrou** (un seul rejeu à la fois, libéré même si le rejeu échoue), pour qu'un double clic ne rejoue pas tout deux fois. Le cas d'usage est un objet unique dans l'application, sinon le verrou ne servirait à rien.
- **Adaptateur** `RejeuDeLaDltKafka` (`infrastructure/adapter/out/kafka`) :
  - il note la fin de la DLT au départ et ne lit pas au-delà : un message qui échoue encore retourne dans la DLT derrière cette limite, sans boucle infinie ;
  - il republie chaque message avec la même clé et la même partition, donc l'ordre par modèle est conservé ;
  - il a son propre groupe de consommateurs (`reporting-service-rejeu`) et n'enregistre sa position qu'en fin de rejeu, jusqu'à la limite notée : un second rejeu ne reprend que les nouveaux messages morts, et un message mort arrivé pendant le rejeu n'est pas perdu.
- **Tests** : 4 pour le cas d'usage (nombre rejoué, second rejeu refusé pendant qu'un autre tourne, nouveau rejeu possible ensuite, verrou libéré après une panne), 4 avec un vrai Kafka pour l'adaptateur (rejeu avec les clés, DLT vide, pas de second rejeu des mêmes messages, seulement les nouveaux), 4 pour le contrôleur (200, 409, un seul rejeu par appel, lecture refusée en 405).
- **Limites** : un message illisible rejoué échoue de nouveau et retourne dans la DLT, donc chaque rejeu le renvoie ; il faut corriger la cause (ou purger le topic) avant. Le point d'accès `/admin` n'est **pas protégé** : acceptable en local, à sécuriser avant toute vraie exposition. Seule une DLT à une partition est testée. Le rejeu est limité à 30 secondes.

### Surveiller la DLT (fait)

`GET /admin/dlt` (port 8081) renvoie `{"enAttente": n}` : le nombre de messages morts qui n'ont pas encore été rejoués. C'est ce chiffre qui dit s'il faut lancer un rejeu.

- Calcul (`SurveillanceDltKafka`) : fin de la DLT moins la position enregistrée par le groupe de rejeu (`reporting-service-rejeu`) ; sans position enregistrée, on compte depuis le début de la DLT.
- La consultation ne modifie rien : elle ne s'abonne à rien et ne valide aucune position, donc consulter n'empêche jamais un rejeu ensuite (un test le vérifie).
- Découpage : port d'entrée `ConsulterMessagesEnAttente`, port de sortie `SurveillanceDlt`, cas d'usage `ConsulterMessagesEnAttenteHandler` (simple délégation), contrôleur `EtatDltController`. Les beans sont dans `ConfigurationRejeu`.
- **Tests** : 1 pour le cas d'usage, 5 avec un vrai Kafka pour l'adaptateur (DLT vide, messages comptés, zéro après un rejeu, seulement les nouveaux après un rejeu, consultation sans effet de bord), 4 pour le contrôleur.
- Même limite que le rejeu : le point d'accès `/admin` n'est pas protégé.

### Observabilité avec Actuator (fait)

Spring Boot Actuator ajoute des points d'accès destinés à l'exploitation. Ils sont sur le même port que le service (8081).

- `GET /actuator/health` : `UP` ou `DOWN` pour l'ensemble, avec le détail de chaque composant (`management.endpoint.health.show-details=always`). C'est ce qu'interrogent Kubernetes ou Cloud Run pour décider de redémarrer un service ou de lui envoyer du trafic.
- `GET /actuator/metrics` : mémoire, threads, requêtes HTTP… fournis par Micrometer sans code (`management.endpoints.web.exposure.include=health,metrics`).
- **Trois indicateurs sur mesure**, tous construits avec la même classe `SanteDependance` (dossier `infrastructure/health`) : elle reçoit une « vérification » qui renvoie des détails ou lève une erreur, et en déduit `UP` ou `DOWN`.
  - `bigQuery` : le dataset existe (`VerificationBigQuery`).
  - `kafka` : le cluster répond, avec son nombre de nœuds (`VerificationKafka`, délai de 3 secondes pour ne pas bloquer le point d'accès quand Kafka est en panne).
  - `dlt` : le nombre de messages morts en attente, repris du cas d'usage `ConsulterMessagesEnAttente`. Une DLT non vide ne fait pas passer le service en `DOWN` : c'est un signal à surveiller, pas une panne.
- Le nom d'un composant vient du nom du bean sans le suffixe `HealthIndicator` (`bigQueryHealthIndicator` donne `bigQuery`). Les beans sont dans `ConfigurationSante`.
- **Spring Boot 4** a déplacé ces classes : `Health` et `HealthIndicator` sont dans `org.springframework.boot.health.contributor` (et non plus `org.springframework.boot.actuate.health`).
- **Tests** : 3 pour `SanteDependance` (UP avec détails, DOWN sur erreur, DOWN sur exception vérifiée), 2 pour Kafka (nombre de nœuds, cluster injoignable), 2 pour BigQuery avec l'émulateur (dataset présent, dataset absent) et 3 qui démarrent l'application complète avec Kafka et l'émulateur et l'interrogent en HTTP (santé `UP` avec les trois composants, DLT vide, métriques exposées).
- **Limites** : les détails de santé sont visibles sans authentification, acceptable en local ; l'indicateur `dlt` ouvre un client Kafka à chaque appel.

#### Actuator dans le catalogue (fait)

Même mécanisme dans `catalog-service` (port 8080), avec une différence : MongoDB n'a pas besoin de code. Dès qu'Actuator est présent, Spring Boot ajoute tout seul le composant `mongo`. Il reste un seul indicateur sur mesure, `kafka`, construit avec une copie de `SanteDependance` et de `VerificationKafka` (chaque service reste autonome, sans bibliothèque commune) et lisant `catalog.kafka.bootstrap-servers`.

- **Tests** : 3 pour `SanteDependance`, 1 pour `VerificationKafka` (broker injoignable) et 3 qui démarrent le catalogue complet avec Kafka et MongoDB (Testcontainers) et l'interrogent en HTTP : santé `UP` avec `kafka` (1 nœud), présence de `mongo`, métriques exposées.
- **Pas encore fait** : Actuator dans `quality-service` et `notification-service`. Ils n'ont pas de serveur web (juste `spring-boot-starter`) : il faudra ajouter `spring-boot-starter-webmvc`, leur donner un port (8082 et 8083 sont libres) et réutiliser `SanteDependance` ; PostgreSQL sera fourni par Spring Boot (composant `db`).

### Essai à la main du reporting

1. `docker compose up -d` (pour cet essai, seuls `catalog-mongo`, `catalog-kafka` et `reporting-bigquery` sont nécessaires).
2. Lancer `CatalogServiceApplication` (port 8080) et `ReportingApplication` (port 8081).
3. Créer un produit et des variants dans le portail (`npm run dev` dans `seller-portal`).
4. Interroger l'émulateur. Dans Git Bash :

```
curl -s -X POST -H "Content-Type: application/json" "http://localhost:9050/bigquery/v2/projects/reporting/queries" -d '{"query":"SELECT categorie, COUNT(*) AS n FROM `reporting.reporting.evenements_catalogue` WHERE type = \"MODELE_SOUMIS\" GROUP BY categorie","useLegacySql":false}'
```

La réponse contient `rows` avec une ligne par catégorie. Le nom de la table est `projet.dataset.table`. Dans PowerShell, la commande équivalente est `Invoke-RestMethod` avec le même corps JSON.

Pour lire les statistiques par le service lui-même (reporting lancé, Kafka et l'émulateur démarrés) :

```
curl -s http://localhost:8081/statistiques
```

### Ce qui reste

Le point d'accès REST alimente le bloc « Statistiques du catalogue » du portail vendeur (voir plus bas).

Limites à traiter plus tard : l'enregistrement fait « regarder si l'événement existe, puis l'ajouter », ce qui laisse une petite fenêtre de doublon si deux messages identiques arrivent en même temps ; l'adaptateur n'a été essayé qu'avec l'émulateur, pas avec le vrai BigQuery (le SQL géré peut différer, et l'insertion en flux peut dépendre du type de compte Google) ; et l'émulateur tourne sans volume et garde ses données en mémoire : un conteneur recréé, ou simplement arrêté puis redémarré, repart sans données, alors que le groupe de consommateurs a déjà validé ses positions dans Kafka (pour tout relire, changer le `group-id`).

## Portail vendeur (Vue.js)

Le dossier `seller-portal` est une application web à part, à la racine du dépôt. Ce n'est pas un module Maven : elle a son propre `package.json` (l'équivalent du `pom.xml`) et ses dépendances sont dans `node_modules/`, jamais commité.

### Les outils

| Outil | Rôle |
| --- | --- |
| Vue 3 | Construit l'écran à partir de composants (fichiers `.vue`) |
| Vite | Serveur de développement sur `http://localhost:5173` et fabrication de la version finale |
| Vitest | Lance les tests, comme JUnit côté Java (`npm test`) |
| Proxy Vite | Transmet les appels `/modeles` au catalogue (`http://localhost:8080`) et `/statistiques` au reporting (`http://localhost:8081`) : le navigateur refuse qu'une page de `localhost:5173` appelle directement `localhost:8080` (règle CORS), et les services n'ont pas besoin de changer |

### Les dossiers

```
seller-portal/
  index.html            page unique, point d'entrée de Vite
  vite.config.js        proxys vers le catalogue et le reporting, réglage des tests
  package.json
  src/
    main.js             démarre l'application
    App.vue             assemble les composants
    api/                tout ce qui parle aux services (HTTP)
    components/         les composants d'écran
```

Les tests sont rangés à côté du fichier qu'ils testent (`catalogApi.test.js` à côté de `catalogApi.js`). Règle de dépendance, comme en hexagonal : les composants appellent `api/`, jamais `fetch` directement.

### Les composants

- `api/catalogApi.js` : le seul endroit qui fait du HTTP. `soumettreModele` envoie `POST /modeles`, `ajouterVariant` envoie `POST /modeles/{id}/variants`. `listerModeles` envoie `GET /modeles` avec les filtres facultatifs (catégorie, vendeur), la page et la taille ; `lireModele` envoie `GET /modeles/{id}`. Un refus du catalogue devient une `ErreurCatalogue` (code HTTP et corps de la réponse).
- `components/FormulaireModele.vue` : le formulaire « Créer un produit ». Une fois le produit créé, il annonce l'événement `cree` avec l'identifiant et les axes.
- `components/FormulaireVariant.vue` : un champ par axe, affiché sous le premier formulaire une fois le produit créé.
- `api/reportingApi.js` : `lireStatistiques` envoie `GET /statistiques`. Un refus du reporting devient une `ErreurReporting` (code HTTP).
- `components/StatistiquesCatalogue.vue` : charge les statistiques à l'affichage et montre l'un des quatre états : chargement, erreur (« indisponibles »), aucune donnée, ou deux tableaux (modèles par catégorie, par vendeur) et le nombre de variants. Le bouton « Actualiser » relit les statistiques.
- `components/ListeModeles.vue` : la liste des produits (nom, catégorie, vendeur, nombre de variants), avec filtres par catégorie et par vendeur, boutons Précédent / Suivant et Actualiser. Le catalogue ne renvoie pas de total : « Suivant » est désactivé quand une page compte moins de 20 produits. Changer de filtre revient à la première page. Le bouton « Voir » annonce l'identifiant choisi (événement `selection`).
- `components/DetailModele.vue` : le détail d'un produit (fiche technique et tableau des variants, avec une colonne par axe dans l'ordre des axes). Il gère quatre états : chargement, introuvable (404), erreur, affichage. Le bouton « Fermer » annonce l'événement `ferme`.
- `App.vue` : relie les composants. Le formulaire de variant reçoit l'identifiant et les axes du produit créé ; la liste se recharge quand un produit est créé (en changeant sa clé `:key`) ; le produit choisi dans la liste s'affiche dans le détail ; le bloc de statistiques est en dessous. Quand on ajoute un variant, le compteur de la liste ne bouge qu'après un clic sur Actualiser.

### Fiche technique et axes de variation

- La **fiche technique** (les attributs) regroupe ce qui est identique pour toutes les versions : `marque = Bosch`, `matière = coton`.
- Les **axes de variation** sont les *noms* des critères qui changent d'une version à l'autre : `couleur`, `taille`. On les saisit à la création du produit, sans valeurs.
- Chaque **variant** donne ensuite une *valeur* pour chaque axe : `couleur = rouge`, `taille = XL`. Le nom de l'axe est l'étiquette qui relie le produit à ses variants.

### Lancer le portail

1. Démarrer les conteneurs (`docker compose start`), l'application `CatalogServiceApplication` (port 8080) et, pour le bloc de statistiques, `ReportingApplication` (port 8081). Sans le reporting, le bloc affiche « indisponibles » et le reste du portail fonctionne.
2. Dans `seller-portal` : `npm install` la première fois, puis `npm run dev`, et ouvrir `http://localhost:5173`.
3. Les tests : `npm test` (64 tests, sans catalogue ni réseau : `fetch` est remplacé par un faux).

## Architecture hexagonale et règles du code

Chaque service est découpé en trois couches, et les dépendances ne vont que dans un sens : l'infrastructure connaît l'application, l'application connaît le domaine, jamais l'inverse.

| Couche | Contenu | Peut dépendre de |
| --- | --- | --- |
| `domain` | Les objets et règles métier (`Livraison`, `PolitiqueDeRelance`, `SignatureWebhook`, `Modele`…) | Le JDK seulement |
| `application` | Les cas d'usage (`...Handler`) et les **ports** : `port.in` = ce que le service sait faire, `port.out` = ce dont il a besoin | Le domaine |
| `infrastructure` | Les **adaptateurs** qui branchent le monde réel (REST, Kafka, MongoDB, PostgreSQL, HTTP) et la configuration | Tout |

- Un **port** est une interface. Exemple : `EnvoiWebhook` (port de sortie) est implémenté par `EnvoiWebhookHttp` (adaptateur) ; le cas d'usage ne sait pas qu'il parle en HTTP.
- Conséquence : on teste les cas d'usage avec de faux adaptateurs en mémoire, sans Docker.
- Les règles sont vérifiées par des tests **ArchUnit** (`ArchitectureTest`) : le domaine ne dépend que du JDK ; l'application ne dépend ni de l'infrastructure ni de Spring.
- Paquets : `io.github.abdeljalil59.catalogquality.<catalog|quality|notification|reporting>` suivis de `domain`, `application`, `infrastructure`.
- Maven : un projet racine `marketplace-catalog-quality` et un module par service, avec Java 25, Spring Boot 4.1.3 (import du BOM), Testcontainers 2.0.5, JUnit 6.1.3 et ArchUnit 1.5.1.

## Méthode de travail : TDD et Git

### Le cycle d'un paquet

1. Créer la branche : `git switch main`, `git pull`, `git switch -c feature/CQ-<n>-description`.
2. Écrire les **tests d'abord**, puis lancer `mvn -pl <module> test` : on doit voir une erreur de compilation ou des tests rouges.
3. Écrire le code, puis lancer `mvn -pl <module> verify` : tout doit être vert, avec `BUILD SUCCESS`.
4. Depuis la **racine** du dépôt : `git add .`, `git status` (vérifier la liste), `git commit -m "CQ-<n> ..."`, `git push --set-upstream origin <branche>`.
5. Ouvrir la pull request, attendre le job `build` (`mvn -B verify`) vert, fusionner.
6. Après la fusion seulement : `git switch main`, `git pull`, `git branch -d <branche>`.

### Pièges rencontrés

- Ouvrir IntelliJ sur le dossier **racine**, pas sur un seul module.
- Créer chaque fichier dans le bon module (clic droit sur le module concerné) : un fichier créé dans le mauvais module a déjà fait apparaître une dépendance cyclique.
- Ne jamais cliquer sur « Add dependency » : IntelliJ modifie alors les `pom.xml` à ta place.
- Docker Desktop doit tourner pour les tests Testcontainers (MongoDB, Kafka, PostgreSQL).
- Ton MongoDB installé sur Windows occupe le port 27017 : celui de Docker est publié sur 27018.
- Toujours lire `git status` avant de commiter : il ne doit lister que des fichiers du module attendu.

### Docker Compose

Le fichier `docker-compose.yml` à la racine démarre `catalog-mongo` (MongoDB 8.0 en replica set `rs0`, port 27018) et `catalog-kafka` (Kafka `apache/kafka:4.0.0`, port 9092). Le conteneur notification-postgres (PostgreSQL 17, port 5433, base notification) sert à notification-service ; quality-postgres (PostgreSQL 17, port 5434, base quality) sert à quality-service ; reporting-bigquery (émulateur BigQuery `ghcr.io/goccy/bigquery-emulator:0.6.5`, port 9050, projet `reporting`) sert à reporting-service. Pour alléger la machine, `docker compose stop postgres quality-postgres` arrête les deux bases dont on n'a pas besoin pour l'essai du reporting. Un docker compose down supprime les données (pas de volume) : pour faire une pause, utiliser docker compose stop puis docker compose start.

### Essai à la main de la chaîne webhooks

1. `docker compose up -d` démarre MongoDB, Kafka et PostgreSQL ; attendre que les statuts soient `healthy`.
2. `java tools/RecepteurWebhook.java secret-du-vendeur` lance un faux vendeur sur le port 9000 : il recalcule la signature et affiche VALIDE ou INVALIDE.
3. Lancer `NotificationApplication` dans IntelliJ (flèche verte du `main`) : Flyway crée les tables.
4. Abonner un vendeur en SQL, puis envoyer un `ModeleSoumis` dans Kafka à la main.
5. Le faux vendeur affiche le webhook reçu, et la table `livraison` passe à `LIVREE`.

```bash
docker exec notification-postgres psql -U notification -d notification -c "INSERT INTO abonnement (vendeur, url, secret) VALUES ('vendeur-demo', 'http://127.0.0.1:9000/webhook', 'secret-du-vendeur');"

echo '{"eventId":"evt-demo-1","type":"ModeleSoumis","version":1,"aggregateId":"modele-demo-1","occurredAt":"2026-12-15T11:00:00Z","data":{"nom":"Perceuse XR","categorie":"Outillage","vendeur":"vendeur-demo","attributs":{"marque":"Bosch"},"axes":["couleur"]}}' | docker exec -i catalog-kafka /opt/kafka/bin/kafka-console-producer.sh --bootstrap-server localhost:9092 --topic catalog.modeles.v1
```

Dans Git Bash, la dernière commande se préfixe par `MSYS_NO_PATHCONV=1` (sinon le chemin `/opt/...` est déformé) ; dans PowerShell, pas de préfixe. L'abonnement doit exister avant le message, sinon l'événement est ignoré.

Avec le vrai catalogue : lancer aussi `QualityApplication` et `CatalogServiceApplication`, soumettre un modèle par `POST http://localhost:8080/modeles`, puis lire la table `evaluation` dans `quality-postgres` et la table `livraison` dans `notification-postgres`. Les anciens événements du topic sont relus au démarrage d'un service dont le groupe Kafka est neuf (`earliest`) ; la table `evenement_traite` évite de les traiter deux fois.

### Lab S3 et Athena, sans Java (fait)

Préparation à une mission où les données vivent sur AWS (S3 pour les fichiers, Athena pour les interroger en SQL). Le dossier `lab-athena/` du repo s'utilise sans écrire de Java.

- **Idée** : dans un data lake, le stockage, la description des tables et le calcul sont trois briques séparées. S3 garde des fichiers (JSON, CSV, Parquet). Un catalogue (Glue) décrit chaque table : un nom, des colonnes, un dossier S3 et un format. Athena lit le catalogue, va chercher les fichiers concernés et exécute le SQL, jointures comprises. Il n'y a ni clé primaire ni contrainte : les contrôles sont à la charge des couches.
- **Trois couches** : bronze (JSON brut tel que reçu), silver (contrôlé, dédoublonné, en général en Parquet), gold (croisé et agrégé pour le métier).
- **Partition** : le dossier `dt=2026-12-22` dans la clé S3. Filtrer dessus (`WHERE dt = ...`) évite de lire tous les fichiers, donc réduit le temps et le coût.
- **Émulateur** : MiniStack (service `ministack` de `docker-compose.yml`, port 4566, image `full` qui contient Athena). Il garde tout en mémoire : après `docker compose stop`, relancer `setup.ps1`. Il exécute le SQL avec DuckDB et non avec Trino comme le vrai Athena, et `CREATE DATABASE` y passe par Glue.
- **Contenu** : 79 événements du catalogue rangés par date, un fichier de vendeurs, `setup.ps1` (bucket, envoi des fichiers, base `lake`, tables `evenement` et `vendeur`), `sql.ps1` (lance un fichier `.sql` et affiche le résultat), 8 exercices avec corrections testées (agrégats, partition, jointures, `LEFT JOIN`, fonction fenêtre, table gold).
- **Pas fait** : écrire les couches bronze, silver et gold depuis le code Java (abandonné au profit de la pratique SQL), essai sur le vrai AWS.

## Où on en est et ce qui reste

Au 22 décembre 2026 : 247 tests Java verts (catalogue 66, qualité 40, notification 61, reporting 80) et 64 tests pour le portail vendeur.

| Service | Fait | Reste |
| --- | --- | --- |
| catalog-service | Écriture, outbox, relais Kafka, CQRS (projection, liste, détail, statistiques), santé et métriques (Actuator : `mongo` et `kafka`) | Rien de prévu |
| quality-service | Domaine, cas d'usage, PostgreSQL, Kafka avec retries et DLT, application Spring Boot, PostgreSQL dans Docker Compose, test de bout en bout, essai avec le vrai catalogue | Rien de prévu |
| notification-service | Domaine, cas d'usage, envoi HTTP signé, adaptateurs PostgreSQL, registre modèle → vendeur, consommateur Kafka avec retries et DLT, planificateur, application Spring Boot, PostgreSQL dans Docker Compose, faux vendeur de test, essai complet à la main puis avec le vrai catalogue | Rien de prévu |
| reporting-service | Domaine, cas d'usage, port de sortie, test d'architecture, adaptateur BigQuery testé avec l'émulateur, consommateur Kafka avec retries et DLT, application Spring Boot, émulateur dans Docker Compose, test de bout en bout, essai avec le vrai catalogue, point d'accès REST `GET /statistiques`, rejeu de la DLT (`POST /admin/dlt/rejouer`), nombre de messages en attente (`GET /admin/dlt`), santé et métriques (Actuator) | Essai avec le vrai BigQuery |
| seller-portal | Socle Vue 3 + Vite + Vitest, client du catalogue, formulaire de création de produit, ajout de variants, bloc de statistiques lu sur le reporting, liste filtrée et paginée, détail d'un produit, essai à la main avec le vrai catalogue, tests lancés par GitHub Actions | Style de l'écran |

Prochaines étapes du plan :

1. Faire tourner les trois services ensemble (catalogue, qualité, notification) avec un seul scénario d'essai.
2. Finitions : Actuator dans qualité et notification, surveillance du retard des consommateurs, rejeu et surveillance de la DLT dans les autres services, protection du point d'accès `/admin`, style du portail.

## Glossaire

| Terme | Sens dans le projet |
| --- | --- |
| Agrégat | Un groupe d'objets modifiés ensemble et protégés par ses règles (`Modele` et ses variants) |
| Invariant | Règle que l'agrégat refuse de violer |
| Port / adaptateur | Interface décrite par l'application / classe qui la branche au monde réel |
| Outbox | Table où l'on écrit les événements à publier, dans la même transaction que les données |
| Idempotent | Qui donne le même résultat qu'on le fasse une ou deux fois |
| CQRS | Séparer le modèle d'écriture du modèle de lecture |
| Projection | Copie mise à jour à chaque événement pour servir la lecture |
| Topic | Fil de messages Kafka |
| Groupe de consommateurs | Ensemble d'instances qui se partagent un topic ; chaque service a le sien |
| DLT | *Dead-letter topic* : où vont les messages qu'on ne peut pas traiter |
| Webhook | Appel HTTP que nous faisons à l'adresse d'un vendeur quand il se passe quelque chose |
| HMAC-SHA256 | Empreinte d'un message calculée avec un secret partagé, qui prouve l'origine et l'intégrité |
| Replica set | Mode de MongoDB nécessaire aux transactions |
| Flyway | Outil qui applique les scripts de création de tables dans l'ordre |
| Testcontainers | Bibliothèque qui démarre de vrais conteneurs (MongoDB, Kafka, PostgreSQL) pour les tests |
| TDD | Écrire le test, le voir échouer, écrire le code, le voir réussir |
| ArchUnit | Bibliothèque qui vérifie les règles d'architecture dans des tests |
