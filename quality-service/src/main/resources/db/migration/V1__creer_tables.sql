CREATE TABLE evaluation (
                            modele_id          UUID PRIMARY KEY,
                            nom                TEXT NOT NULL,
                            attributs          JSONB NOT NULL,
                            nombre_de_variants INTEGER NOT NULL
);

CREATE TABLE evenement_traite (
                                  event_id  TEXT PRIMARY KEY,
                                  traite_le TIMESTAMPTZ NOT NULL DEFAULT now()
);