-- =========================================================
-- TABLES TECHNIQUES : historique des imports
--
-- Exécuté après 002-table.sql par docker-entrypoint-initdb.d (ordre alphabétique). Écrit en
-- CREATE ... IF NOT EXISTS : le script peut aussi être lancé tel quel sur une base existante,
-- autant de fois que nécessaire.
--
-- Chaque action d'import (simulation comprise) est historisée dans import_job, avec les fichiers
-- reçus (import_fichier) et les erreurs constatées (import_erreur). Une erreur identique (même
-- fichier, même colonne, même description) n'occupe qu'une ligne : les lignes du fichier concernées
-- sont regroupées en plages (« 2-15,17 »). La valeur fautive n'est jamais enregistrée.
-- =========================================================

-- =========================================================
-- TABLE : IMPORT_JOB
-- statut : EN_ATTENTE -> EN_COURS -> REUSSI ou ECHOUE (pending, running, succeeded, failed).
-- =========================================================
CREATE TABLE IF NOT EXISTS import_job (
    id              SERIAL PRIMARY KEY,
    statut          VARCHAR(20) NOT NULL DEFAULT 'EN_ATTENTE',
    simulation      BOOLEAN NOT NULL DEFAULT FALSE,   -- vrai : contrôles seuls, rien n'est écrit
    utilisateur_id  INT NOT NULL,                     -- auteur de l'import
    date_creation   TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    date_debut      TIMESTAMP,
    date_fin        TIMESTAMP,
    lignes_lues     INT NOT NULL DEFAULT 0,
    lignes_creees   INT NOT NULL DEFAULT 0,
    nombre_erreurs  INT NOT NULL DEFAULT 0,           -- une par ligne et par règle non respectée
    message         TEXT,                             -- erreur technique, sans valeur des fichiers
    CONSTRAINT fk_import_job_utilisateur
        FOREIGN KEY (utilisateur_id) REFERENCES utilisateur(id),
    CONSTRAINT ck_import_job_statut
        CHECK (statut IN ('EN_ATTENTE', 'EN_COURS', 'REUSSI', 'ECHOUE'))
);

-- Un seul import actif à la fois : deux lignes EN_ATTENTE ou EN_COURS sont refusées par la base.
CREATE UNIQUE INDEX IF NOT EXISTS uk_import_job_actif
    ON import_job ((TRUE)) WHERE statut IN ('EN_ATTENTE', 'EN_COURS');

-- Historique consulté du plus récent au plus ancien.
CREATE INDEX IF NOT EXISTS idx_import_job_date_creation ON import_job (date_creation DESC);

-- =========================================================
-- TABLE : IMPORT_FICHIER
-- Un fichier reçu par un import, et la table détectée par son en-tête.
-- =========================================================
CREATE TABLE IF NOT EXISTS import_fichier (
    id             SERIAL PRIMARY KEY,
    job_id         INT NOT NULL,
    nom_fichier    VARCHAR(255) NOT NULL,
    table_cible    VARCHAR(50),        -- null si l'en-tête n'est reconnu par aucune table
    ordre          INT,                -- ordre de traitement de la table (1 = role ... 11 = photo)
    lignes_lues    INT NOT NULL DEFAULT 0,
    lignes_creees  INT NOT NULL DEFAULT 0,
    CONSTRAINT fk_import_fichier_job
        FOREIGN KEY (job_id) REFERENCES import_job(id)
        ON DELETE CASCADE
);

CREATE INDEX IF NOT EXISTS idx_import_fichier_job ON import_fichier (job_id);

-- =========================================================
-- TABLE : IMPORT_ERREUR
-- Une erreur d'import : une ligne par (fichier, colonne, description), quel que soit le nombre de
-- lignes du fichier concernées.
-- =========================================================
CREATE TABLE IF NOT EXISTS import_erreur (
    id           SERIAL PRIMARY KEY,
    job_id       INT NOT NULL,
    nom_fichier  VARCHAR(255) NOT NULL,
    table_cible  VARCHAR(50),
    colonne      VARCHAR(100),           -- null : erreur sur toute la ligne ou tout le fichier
    description  VARCHAR(500) NOT NULL,  -- règle non respectée, jamais la valeur fautive
    lignes       TEXT,                   -- plages de lignes (en-tête = 1) ; null : tout le fichier
    occurrences  INT NOT NULL,
    CONSTRAINT fk_import_erreur_job
        FOREIGN KEY (job_id) REFERENCES import_job(id)
        ON DELETE CASCADE,
    -- NULLS NOT DISTINCT (PostgreSQL 15+) : deux erreurs sans colonne sont aussi des doublons.
    CONSTRAINT uk_import_erreur
        UNIQUE NULLS NOT DISTINCT (job_id, nom_fichier, colonne, description)
);

CREATE INDEX IF NOT EXISTS idx_import_erreur_job ON import_erreur (job_id);
