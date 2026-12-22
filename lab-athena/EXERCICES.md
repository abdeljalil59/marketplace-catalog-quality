# Lab S3 + Athena (en local, sans Java)

## Ce que tu as
- `donnees/evenements/dt=AAAA-MM-JJ/*.json` : 79 evenements du catalogue (couche **bronze**), un fichier par evenement, ranges par date.
- `donnees/vendeurs/vendeurs.csv` : table de reference (id, nom, pays).
- Deux tables Athena : `evenement` (JSON, partitionnee par `dt`) et `vendeur` (CSV).
- Dans `evenement`, `data` est une structure : on lit ses champs avec `data.categorie`, `data.vendeur`, `data.nom`, `data.couleur`.

## Mode d'emploi
1. Docker Desktop allume, puis : `docker compose up -d ministack`
2. `.\setup.ps1` (une fois par demarrage de MiniStack)
3. Pour chaque exercice : cree TON fichier `sql/mes-requetes/exN.sql`, ecris la requete, lance `.\sql.ps1 sql/mes-requetes/exN.sql`.
4. Compare avec `corrections/exN.sql` seulement apres avoir essaye.

## Exercices (du plus simple au plus utile pour la mission)
1. Combien d'evenements de chaque `type` ?
2. Combien de modeles soumis par categorie le 2026-12-20 ? (filtre sur la partition `dt`)
3. Nombre de modeles soumis par vendeur, avec le **nom** et le **pays** du vendeur (jointure avec `vendeur`).
4. Modeles soumis par jour et par pays (jointure + deux colonnes de regroupement).
5. Pour chaque modele soumis, son nombre de variants ajoutes (jointure de `evenement` avec lui-meme, `LEFT JOIN`).
6. Les modeles qui n'ont aucun variant (`LEFT JOIN` puis `IS NULL`).
7. Dedoublonnage : garder un seul evenement par `eventId` (fonction fenetre `ROW_NUMBER`). C'est ce que fait la couche **silver**.
8. Pour chaque categorie : nombre de modeles et nombre de vendeurs distincts. C'est un exemple de table **gold**.

## Ce qu'il faut retenir
- Une table Athena = un nom + des colonnes + un dossier S3. Les donnees restent dans les fichiers.
- Filtrer sur la partition (`dt = ...`) evite de lire tous les fichiers : c'est ce qui fait baisser le cout sur le vrai Athena.
- Donne toujours un alias aux colonnes calculees (`COUNT(*) AS nb`) : le nom automatique depend du moteur.
- Limites de cet emulateur : MiniStack execute le SQL avec DuckDB, pas avec Trino comme le vrai Athena. Pour les requetes de ces exercices ca revient au meme, mais certaines fonctions peuvent differer. La commande `CREATE DATABASE` ne passe pas en SQL ici (le script passe par Glue) alors qu'elle passe sur le vrai AWS.
