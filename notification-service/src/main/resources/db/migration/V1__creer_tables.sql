CREATE TABLE abonnement (
                            vendeur TEXT PRIMARY KEY,
                            url     TEXT NOT NULL,
                            secret  TEXT NOT NULL
);

CREATE TABLE modele_vendeur (
                                modele_id TEXT PRIMARY KEY,
                                vendeur   TEXT NOT NULL
);

CREATE TABLE livraison (
                           id                  UUID PRIMARY KEY,
                           evenement_id        TEXT NOT NULL,
                           vendeur             TEXT NOT NULL,
                           url                 TEXT NOT NULL,
                           corps               TEXT NOT NULL,
                           statut              TEXT NOT NULL,
                           tentatives          INTEGER NOT NULL,
                           prochaine_tentative TIMESTAMPTZ NOT NULL,
                           derniere_erreur     TEXT,
                           UNIQUE (evenement_id, vendeur)
);

CREATE INDEX livraison_dues ON livraison (prochaine_tentative) WHERE statut = 'EN_ATTENTE';