# Marketplace Catalog Quality

Projet d'apprentissage : une petite plateforme de **qualité de catalogue pour une marketplace**, construite en microservices, en architecture hexagonale et en TDD. Elle s'inspire de ce que fait une équipe « Catalog Quality » : un vendeur propose des produits, la plateforme vérifie qu'ils sont complets, prévient le vendeur et garde l'historique pour l'analyse.

> Référence détaillée : [`docs/memo-fonctionnement.md`](docs/memo-fonctionnement.md) (le fonctionnement de chaque brique, les choix, les pièges rencontrés).

## Ce que fait le projet

Un vendeur crée un **modèle** de produit (par exemple « Perceuse XR ») et ses **variants** (18 V rouge, 18 V bleu…). Chaque changement devient un **événement** publié dans Kafka. Trois services le lisent, chacun pour son propre rôle :

```mermaid
flowchart LR
    V["Vendeur<br/>(portail Vue.js)"] -->|"REST"| C["catalog-service"]
    C -->|"une transaction"| M[("MongoDB<br/>modèle + outbox + lecture")]
    C -->|"relais de l'outbox"| K{{"Kafka<br/>catalog.modeles.v1"}}
    K --> Q["quality-service"]
    K --> N["notification-service"]
    K --> R["reporting-service"]
    Q --> PQ[("PostgreSQL")]
    N --> PN[("PostgreSQL")]
    R --> BQ[("BigQuery<br/>émulateur")]
    N -->|"webhook signé"| V
    R -->|"GET /statistiques"| V
```

| Service | Rôle | Stockage | Port HTTP |
| --- | --- | --- | --- |
| `catalog-service` | Reçoit les modèles et variants, applique les règles métier, publie les événements, répond aux lectures (CQRS) | MongoDB | 8080 |
| `quality-service` | Évalue la conformité de chaque modèle | PostgreSQL | aucun |
| `notification-service` | Prévient chaque vendeur par un webhook signé, avec relances | PostgreSQL | aucun |
| `reporting-service` | Garde l'historique des événements et calcule des statistiques | BigQuery (émulateur) | 8081 |
| `seller-portal` | Portail vendeur : création de produit et de variants, liste, détail, statistiques | aucun | 5173 |

## Ce qu'on y trouve

- **Architecture hexagonale** : `domain` (le JDK seulement), `application` (cas d'usage et ports), `infrastructure` (adaptateurs REST, Kafka, bases de données). Les règles sont vérifiées automatiquement par des tests **ArchUnit**.
- **Outbox transactionnelle** : le modèle et son événement sont écrits dans la même transaction MongoDB, puis un relais publie dans Kafka. Aucun événement perdu si Kafka est en panne.
- **CQRS** : un modèle pour écrire, un autre (projection) pour lire, avec filtres et pagination.
- **Kafka robuste** : relances avec attente croissante, **DLT** (file des messages en échec), consommateurs idempotents, rejeu manuel de la DLT et suivi du nombre de messages en attente.
- **Webhooks** : envoi signé, relances, protection contre les doublons.
- **Observabilité** : Spring Boot Actuator (santé de MongoDB, Kafka, BigQuery et DLT, métriques) sur `catalog-service` et `reporting-service`.
- **Analytique** : historique des événements dans BigQuery (testé avec un émulateur) et statistiques en REST.
- **Portail Vue 3** testé avec Vitest.
- **Lab S3 et Athena** (dossier [`lab-athena/`](lab-athena/EXERCICES.md)) : entraînement SQL sur des fichiers S3 avec un émulateur AWS local, sans Java.

## Stack

Java 25 · Spring Boot 4.1 · Maven (multi-modules) · Kafka · MongoDB · PostgreSQL (Flyway) · BigQuery (émulateur) · Vue 3 + Vite + Vitest · Docker Compose · Testcontainers · JUnit 6 · ArchUnit · GitHub Actions.

## Prérequis

- JDK 25 et Maven 3.8 ou plus
- Node.js (pour le portail) et npm
- Docker Desktop (conteneurs et tests Testcontainers)
- IntelliJ IDEA, ouvert sur le dossier **racine** du dépôt (pas sur un seul module)

## Démarrer en local

1. **Infrastructure** (à la racine du dépôt) :

   ```bash
   docker compose up -d mongo kafka postgres quality-postgres bigquery-emulator
   ```

   | Conteneur | Service | Port sur la machine |
   | --- | --- | --- |
   | `catalog-mongo` | MongoDB (replica set `rs0`) | 27018 |
   | `catalog-kafka` | Kafka | 9092 |
   | `notification-postgres` | PostgreSQL notification | 5433 |
   | `quality-postgres` | PostgreSQL qualité | 5434 |
   | `reporting-bigquery` | émulateur BigQuery | 9050 |

2. **Services** : dans IntelliJ, lancer la méthode `main` de `CatalogServiceApplication` (8080), `QualityApplication`, `NotificationApplication` et `ReportingApplication` (8081).

3. **Portail** :

   ```bash
   cd seller-portal
   npm install      # la première fois
   npm run dev
   ```

   Puis ouvrir <http://localhost:5173>. Sans le reporting, le bloc de statistiques affiche « indisponibles » et le reste fonctionne.

4. **Vérifier la santé** : <http://localhost:8080/actuator/health> et <http://localhost:8081/actuator/health>.

**Pour arrêter** : arrêter chaque application dans IntelliJ (carré rouge), `Ctrl+C` sur `npm run dev`, puis `docker compose stop`. N'utilise jamais `docker compose down` : les conteneurs n'ont pas de volume et les données seraient perdues.

## Lancer les tests

Depuis la **racine** :

```bash
mvn -B verify
```

Les tests Java utilisent Testcontainers : Docker Desktop doit tourner. Sur une machine à mémoire limitée, ferme IntelliJ avant et limite la mémoire des tests :

```bash
mvn -B verify "-DargLine=-Xmx768m"
```

Un seul module : `mvn -B -pl reporting-service verify`. Le portail : `cd seller-portal && npm test`.

État au 22 décembre 2026 : **247 tests Java** (catalogue 66, qualité 40, notification 61, reporting 80) et **64 tests** pour le portail.

## Méthode de travail

- **TDD** : les tests sont écrits avant le code (rouge, puis vert).
- **Un ticket, une branche, une pull request** : `feature/CQ-<n>-description`.
- **GitHub Actions** : le job `build` (`mvn -B verify`) et le job `portail` (tests et build Vue) doivent être verts avant la fusion.
- **Documentation** : le mémo `docs/memo-fonctionnement.md` est mis à jour dans la même branche que le code qu'il décrit. Les décisions d'architecture sont dans `docs/`.

## Limites connues

- Les points d'accès `/admin` (rejeu et suivi de la DLT) et le détail de la santé ne sont **pas protégés** : acceptable en local, à sécuriser avant toute exposition.
- Actuator n'est installé que sur `catalog-service` et `reporting-service`.
- BigQuery n'a été essayé qu'avec l'émulateur, pas avec le vrai service Google. L'émulateur garde ses données en mémoire.
- Le rejeu et le suivi de la DLT n'existent que dans `reporting-service`.
- Le portail n'a presque pas de style.

## Pistes d'évolution

- Actuator, rejeu et suivi de la DLT dans la qualité et la notification.
- Surveillance du retard des consommateurs Kafka.
- Protection des points d'accès d'administration.
- Écriture de l'historique sur S3 et interrogation avec Athena, pour compléter le lab SQL.
- Essai avec le vrai BigQuery sur Google Cloud.
- Scénario d'essai complet des trois services ensemble.

## Structure du dépôt

```
catalog-service/        Écriture, outbox, CQRS (MongoDB, Kafka)
quality-service/        Évaluation de la qualité (PostgreSQL, Kafka)
notification-service/   Webhooks signés (PostgreSQL, Kafka)
reporting-service/      Historique et statistiques (BigQuery, Kafka, REST)
seller-portal/          Portail vendeur Vue 3
lab-athena/             Exercices SQL sur S3 et Athena (émulateur local)
docs/                   Mémo de fonctionnement et décisions d'architecture
.github/workflows/      Intégration continue (build et portail)
docker-compose.yml      Conteneurs de développement
```

## Auteur

Robert ([abdeljalil59](https://github.com/abdeljalil59)).
