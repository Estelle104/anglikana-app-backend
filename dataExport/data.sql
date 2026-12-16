-- =========================================================
-- INITIALISATION : extensions PostgreSQL
-- Exécuté en premier par docker-entrypoint-initdb.d (ordre alphabétique).
-- =========================================================

-- Types géométriques (GEOMETRY(Polygon/Point, 4326)) des tables diocese, region,
-- district, paroisse et eglise
CREATE EXTENSION IF NOT EXISTS postgis;

-- Recherche insensible aux accents (« Diocese » trouve « Diocèse »)
CREATE EXTENSION IF NOT EXISTS unaccent;

-- =========================================================
-- TABLE : ROLE
-- =========================================================
-- niveau : 1 = Évêque (diocèse, administrateur), 2 = Archidiacre, 3 = Doyen, 4 = Presbytère,
-- 5 = Katekista (église), 6 = Diacre. Plus le niveau est grand, plus l'accès est restreint.
-- Il porte les droits applicatifs.
CREATE TABLE role (
    id          SERIAL PRIMARY KEY,
    nom         VARCHAR(100) NOT NULL,
    niveau      INT NOT NULL,
    description TEXT,
    CONSTRAINT uk_role_niveau UNIQUE (niveau),
    CONSTRAINT ck_role_niveau CHECK (niveau >= 1)
);

-- =========================================================
-- TABLE : CLERGE
-- =========================================================
CREATE TABLE clerge (
    id             SERIAL PRIMARY KEY,
    nom            VARCHAR(100) NOT NULL,
    prenom         VARCHAR(100),
    date_naissance DATE,
    hierarchie     VARCHAR(100),
    telephone      VARCHAR(30),
    email          VARCHAR(150),
    role_id        INT,
    etat           SMALLINT NOT NULL DEFAULT 1,  -- 1 = actif, -1 = supprimé (suppression logique)
    CONSTRAINT fk_clerge_role
        FOREIGN KEY (role_id) REFERENCES role(id),
    CONSTRAINT ck_clerge_etat CHECK (etat IN (1, -1))
);

-- =========================================================
-- TABLE : DIOCESE
-- =========================================================
CREATE TABLE diocese (
    id              SERIAL PRIMARY KEY,
    nom             VARCHAR(150) NOT NULL,
    carte_qgis      GEOMETRY(Polygon, 4326),  -- limite de la zone, importée depuis QGIS
    presentation    TEXT,
    coordonnees     VARCHAR(100),
    responsable_id  INT,
    etat            SMALLINT NOT NULL DEFAULT 1,  -- 1 = actif, -1 = supprimé (suppression logique)
    CONSTRAINT fk_diocese_responsable
        FOREIGN KEY (responsable_id) REFERENCES clerge(id),
    CONSTRAINT ck_diocese_etat CHECK (etat IN (1, -1))
);

-- =========================================================
-- TABLE : REGION
-- =========================================================
CREATE TABLE region (
    id              SERIAL PRIMARY KEY,
    nom             VARCHAR(150) NOT NULL,
    carte_qgis      GEOMETRY(Polygon, 4326),  -- limite de la zone, importée depuis QGIS
    diocese_id      INT NOT NULL,
    responsable_id  INT,
    etat            SMALLINT NOT NULL DEFAULT 1,  -- 1 = actif, -1 = supprimé (suppression logique)
    CONSTRAINT fk_region_diocese
        FOREIGN KEY (diocese_id) REFERENCES diocese(id)
        ON DELETE CASCADE,
    CONSTRAINT fk_region_responsable
        FOREIGN KEY (responsable_id) REFERENCES clerge(id),
    CONSTRAINT ck_region_etat CHECK (etat IN (1, -1))
);

-- =========================================================
-- TABLE : DISTRICT
-- =========================================================
CREATE TABLE district (
    id              SERIAL PRIMARY KEY,
    nom             VARCHAR(150) NOT NULL,
    carte_qgis      GEOMETRY(Polygon, 4326),  -- limite de la zone, importée depuis QGIS
    region_id       INT NOT NULL,
    responsable_id  INT,
    etat            SMALLINT NOT NULL DEFAULT 1,  -- 1 = actif, -1 = supprimé (suppression logique)
    CONSTRAINT fk_district_region
        FOREIGN KEY (region_id) REFERENCES region(id)
        ON DELETE CASCADE,
    CONSTRAINT fk_district_responsable
        FOREIGN KEY (responsable_id) REFERENCES clerge(id),
    CONSTRAINT ck_district_etat CHECK (etat IN (1, -1))
);

-- =========================================================
-- TABLE : PAROISSE
-- =========================================================
CREATE TABLE paroisse (
    id              SERIAL PRIMARY KEY,
    nom             VARCHAR(150) NOT NULL,
    carte_qgis      GEOMETRY(Polygon, 4326),  -- limite de la zone, importée depuis QGIS
    district_id     INT NOT NULL,
    responsable_id  INT,
    etat            SMALLINT NOT NULL DEFAULT 1,  -- 1 = actif, -1 = supprimé (suppression logique)
    CONSTRAINT fk_paroisse_district
        FOREIGN KEY (district_id) REFERENCES district(id)
        ON DELETE CASCADE,
    CONSTRAINT fk_paroisse_responsable
        FOREIGN KEY (responsable_id) REFERENCES clerge(id),
    CONSTRAINT ck_paroisse_etat CHECK (etat IN (1, -1))
);

-- =========================================================
-- TABLE : EGLISE
-- =========================================================
CREATE TABLE eglise (
    id              SERIAL PRIMARY KEY,
    nom             VARCHAR(150) NOT NULL,
    adresse         VARCHAR(255),
    localisation    GEOMETRY(Point, 4326),
    historique      TEXT,
    lien_facebook   VARCHAR(255),
    paroisse_id     INT NOT NULL,
    responsable_id  INT,
    etat            SMALLINT NOT NULL DEFAULT 1,  -- 1 = actif, -1 = supprimé (suppression logique)
    CONSTRAINT fk_eglise_paroisse
        FOREIGN KEY (paroisse_id) REFERENCES paroisse(id)
        ON DELETE CASCADE,
    CONSTRAINT fk_eglise_responsable
        FOREIGN KEY (responsable_id) REFERENCES clerge(id),
    CONSTRAINT ck_eglise_etat CHECK (etat IN (1, -1))
);

-- =========================================================
-- TABLE : HORAIRE_CULTE
-- =========================================================
CREATE TABLE horaire_culte (
    id          SERIAL PRIMARY KEY,
    jour        VARCHAR(20),
    libelle     VARCHAR(150),
    debut       TIME,
    fin         TIME,
    eglise_id   INT NOT NULL,
    CONSTRAINT fk_horaire_eglise
        FOREIGN KEY (eglise_id) REFERENCES eglise(id)
        ON DELETE CASCADE
);

-- =========================================================
-- TABLE : TYPE_RESSOURCE
-- =========================================================
CREATE TABLE type_ressource (
    id   SERIAL PRIMARY KEY,
    nom  VARCHAR(100) NOT NULL
);

-- =========================================================
-- TABLE : RESSOURCE
-- =========================================================
CREATE TABLE ressource (
    id              SERIAL PRIMARY KEY,
    nom             VARCHAR(150) NOT NULL,
    adresse         VARCHAR(255),
    localisation    GEOMETRY(Point, 4326),
    type_id         INT,           -- facultatif (V6) : type pas encore défini
    eglise_id       INT,           -- facultatif (V6) : ressource rattachée à aucune église
    responsable_id  INT,
    etat            SMALLINT NOT NULL DEFAULT 1,  -- 1 = actif, -1 = supprimé (suppression logique)
    CONSTRAINT fk_ressource_type
        FOREIGN KEY (type_id) REFERENCES type_ressource(id),
    CONSTRAINT fk_ressource_eglise
        FOREIGN KEY (eglise_id) REFERENCES eglise(id)
        ON DELETE CASCADE,
    CONSTRAINT fk_ressource_responsable
        FOREIGN KEY (responsable_id) REFERENCES clerge(id),
    CONSTRAINT ck_ressource_etat CHECK (etat IN (1, -1))
);

-- =========================================================
-- TABLE : UTILISATEUR
-- =========================================================
CREATE TABLE utilisateur (
    id              SERIAL PRIMARY KEY,
    nom_utilisateur VARCHAR(100) NOT NULL UNIQUE,
    mot_de_passe    VARCHAR(255) NOT NULL,
    actif           BOOLEAN DEFAULT TRUE,
    clerge_id       INT,
    CONSTRAINT fk_utilisateur_clerge
        FOREIGN KEY (clerge_id) REFERENCES clerge(id)
);

-- =========================================================
-- TABLE : CONTRIBUTION
-- =========================================================
CREATE TABLE contribution (
    id                  SERIAL PRIMARY KEY,
    type_entite         VARCHAR(50) NOT NULL,
    entite_id           INT NOT NULL,
    action              VARCHAR(50),
    date_contribution   TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    statut              VARCHAR(50),
    commentaire         TEXT,
    date_validation     TIMESTAMP,
    utilisateur_id      INT NOT NULL,
    validateur_id       INT,
    CONSTRAINT fk_contribution_utilisateur
        FOREIGN KEY (utilisateur_id) REFERENCES utilisateur(id),
    CONSTRAINT fk_contribution_validateur
        FOREIGN KEY (validateur_id) REFERENCES utilisateur(id)
);

-- =========================================================
-- TABLE : PHOTO
-- (polymorphe : type_entite + entite_id -> eglise, ressource ou clerge)
-- =========================================================
CREATE TABLE photo (
    id           SERIAL PRIMARY KEY,
    url          VARCHAR(255) NOT NULL,
    description  VARCHAR(255),
    date_ajout   DATE DEFAULT CURRENT_DATE,
    type_entite  VARCHAR(50) NOT NULL,   -- 'eglise', 'ressource', 'clerge'
    entite_id    INT NOT NULL
);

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

-- =========================================================
-- INDEX : relations polymorphes, hiérarchie et données spatiales
-- =========================================================

-- Index utiles pour les relations polymorphes
CREATE INDEX idx_photo_entite ON photo (type_entite, entite_id);
CREATE INDEX idx_contribution_entite ON contribution (type_entite, entite_id);

-- =========================================================
-- SPRINT 2 : recherche, index hiérarchiques et spatiaux
-- (voir backoffice/migrations/V2__sprint2_geographie_statistiques.sql)
-- =========================================================

CREATE INDEX idx_region_diocese    ON region    (diocese_id);
CREATE INDEX idx_district_region   ON district  (region_id);
CREATE INDEX idx_paroisse_district ON paroisse  (district_id);
CREATE INDEX idx_eglise_paroisse   ON eglise    (paroisse_id);
CREATE INDEX idx_ressource_eglise  ON ressource (eglise_id);

CREATE INDEX idx_diocese_carte_qgis  ON diocese  USING GIST (carte_qgis);
CREATE INDEX idx_region_carte_qgis   ON region   USING GIST (carte_qgis);
CREATE INDEX idx_district_carte_qgis ON district USING GIST (carte_qgis);
CREATE INDEX idx_paroisse_carte_qgis ON paroisse USING GIST (carte_qgis);
CREATE INDEX idx_eglise_localisation ON eglise   USING GIST (localisation);

-- =========================================================
-- SPRINT 3 : suppression logique (etat = -1)
-- (voir backoffice/migrations/V3__sprint3_rbac.sql)
-- Index partiels : seules les lignes actives sont parcourues par l'API.
-- =========================================================

CREATE INDEX idx_diocese_responsable_actif   ON diocese   (responsable_id) WHERE etat = 1;
CREATE INDEX idx_region_responsable_actif    ON region    (responsable_id) WHERE etat = 1;
CREATE INDEX idx_district_responsable_actif  ON district  (responsable_id) WHERE etat = 1;
CREATE INDEX idx_paroisse_responsable_actif  ON paroisse  (responsable_id) WHERE etat = 1;
CREATE INDEX idx_eglise_responsable_actif    ON eglise    (responsable_id) WHERE etat = 1;
CREATE INDEX idx_ressource_responsable_actif ON ressource (responsable_id) WHERE etat = 1;



INSERT INTO public.role (nom, niveau, description) VALUES
('Évêque', 1, 'Responsable d''un diocèse'),
('Archidiacre', 2, 'Responsable d''une région'),
('Doyen', 3, 'Responsable d''un district'),
('Presbytère', 4, 'Responsable d''une paroisse'),
('Katekista', 5, 'Responsable d''une église'),
('Diacre', 6, NULL),
('Responsable', 7, NULL);

INSERT INTO public.clerge (nom, prenom, date_naissance, hierarchie, telephone, email, role_id, etat) VALUES
('Compte import', NULL, NULL, 'Évêque', NULL, NULL, 1, 1),
('RANARIVELO', 'Samoela Jaona', NULL, 'Évêque', '+261 34 84 372 18', 'jranarivelo@yahoo.com', 1, 1),
('RAMAROLAHY', 'Augustin', NULL, 'Doyen', '+261 34 96 860 37', 'revramarolahyaugustin@gmail.com', 3, 1),
('MARCELLIN', 'Pascal', NULL, 'Diacre', '+261 34 08 255 80', 'pascalmarce@gmail.com', 6, 1),
('RAKOTONIRINA', 'Lantoniaina', NULL, 'Presbytère', '+261 34 43 196 11', 'therevdlantoniaina@gmail.com', 4, 1),
('RALAMBOMANANA', 'Jocelin', NULL, 'Presbytère', '+261 34 03 794 86', 'revjoce@yahoo.fr', 4, 1),
('RAMAROSATA', 'Jean Christian', NULL, 'Presbytère', '+261 34 13 293 00', NULL, 4, 1),
('RAMAROSAONA', 'Pierre', NULL, 'Presbytère', '+261 34 84 492 95', NULL, 4, 1),
('ANDRIANJAKA', 'Nomenjanahary Rivosoa Michel', NULL, 'Doyen', '+261 34 01 099 72', 'rivosoamichel@gmail.com', 3, 1),
('RAKOTOARIVONY', 'Harisendra', NULL, 'Presbytère', '+261 34 90 667 75', 'reverendharisendra@yahoo.com', 4, 1),
('TODISOANIAINA', 'Marcellin', NULL, 'Presbytère', '+261 34 19 280 87', NULL, 4, 1),
('RAFIDIMANANA', 'Joachin Théodore', NULL, 'Presbytère', '+261 34 41 596 24', 'revjoachintheodore@gmail.com', 4, 1),
('RAKOTONDRAVELO', 'Jean Pierre', NULL, 'Presbytère', '+261 34 95 824 41', NULL, 4, 1),
('RAKOTOSON', 'Jeriah Nidah', NULL, 'Presbytère', '+261 34 64 817 08', 'jeriahnidah@gmail.com', 4, 1),
('RAJARISON', 'Olivier Charles', NULL, 'Doyen', '+261 34 37 519 05', 'orajarison@gmail.com', 3, 1),
('RAKOTONIRINA', 'Espérant Kennedy', NULL, 'Presbytère', '+261 34 87 144 78', NULL, 4, 1),
('RATSIMBAZAFY', 'Zandrisoa Josua', NULL, 'Presbytère', '+261 34 63 515 73', 'zandrisoajosua@gmail.com', 4, 1),
('RANJATOARIMANANA', 'Herilala Nadia', NULL, 'Presbytère', '+261 34 19 534 47', NULL, 4, 1),
('RAHENIARIJAONA', 'Jean Clément', NULL, 'Presbytère', '+261 34 39 995 22', 'revraheniarijaona@gmail.com', 4, 1),
('RAHAJANIAINA', 'Jean Claude Arsène', NULL, 'Diacre', '+261 34 19 747 57', NULL, 6, 1),
('RANDRIANIAINA', 'Olivier', NULL, 'Presbytère', '+261 34 90 328 19', NULL, 4, 1),
('RAKOTOARIVONY', 'Lalaina Harimisa', NULL, 'Doyen', '+261 34 45 383 09', 'revrakoto@gmail.com', 3, 1),
('RASAMOELIMAMY', 'Armanda', NULL, 'Diacre', '+261 34 29 606 15', 'mamyr5337@gmail.com', 6, 1),
('RATSIMBAZAFY', 'Solofoniaina Sarobidy', NULL, 'Diacre', '+261 38 69 087 62', 'bidytsimba@gmail.com', 6, 1),
('RAKOTONDRATSIMBA', 'Santatriniaina Rijasoa', NULL, 'Presbytère', '+261 34 73 264 79', 'nysantatrarijasoa@gmail.com', 4, 1),
('RAMAROSAONA', 'Roméo Pierre Mampionona', NULL, 'Presbytère', '+261 34 53 637 54', 'romeomampionona@gmail.com', 4, 1),
('RANDRIANAKOTO', NULL, NULL, 'Diacre', '+261 34 18 149 11', NULL, 6, 1),
('ANDRIAMANGA', 'David', NULL, 'Doyen', '+261 34 43 899 99', NULL, 3, 1),
('ANDRIANOMENJANAHARY', 'Santatriniaina Jeannot', NULL, 'Presbytère', '+261 34 75 704 30', NULL, 4, 1),
('RAZAFIARISON', 'Maurice', NULL, 'Presbytère', '+261 38 49 345 49', NULL, 4, 1),
('MARCEL', 'David', NULL, 'Presbytère', '+261 34 12 900 84', NULL, 4, 1),
('RALAITSIFERANA', 'Fenitriniaina Patrick', NULL, 'Presbytère', '+261 34 36 825 69', 'revfenitrapatrick@gmail.com', 4, 1),
('RAKOTOVAHINY', 'Solomon Augustin', NULL, 'Doyen', '+261 34 70 847 13', NULL, 3, 1),
('RANDRIAMBOLOLONA', 'Mamy Nirina Jean Christian', NULL, 'Presbytère', '+261 34 73 671 84', 'mrandriambololona400@gmail.com', 4, 1),
('RAOBISON', 'Jean Emile', NULL, 'Diacre', '+261 38 50 932 63', NULL, 6, 1),
('RAJAONARIVONY', 'Andriananja', NULL, 'Presbytère', '+261 33 24 669 58', 'revandriananja@gmail.com', 4, 1),
('RAJARISON', 'Valiha Fehizoro', NULL, 'Presbytère', '+261 34 64 732 14', NULL, 4, 1),
('RAKOTOMANANA', 'Rijaniaina', NULL, 'Presbytère', '+261 34 72 592 40', 'rakotomananarijaniaina@gmail.com', 4, 1),
('RAKOTONIAINA', 'Stéphane', NULL, 'Doyen', '+261 34 03 774 97', 'rakotoniainastephane75@gmail.com', 3, 1),
('RANDRIAMORA', 'Eugène Edmond', NULL, 'Presbytère', '+261 34 53 307 25', 'eugenerandriamora@gmail.com', 4, 1),
('RANDRIAMHARITRA', 'Jean Victor', NULL, 'Presbytère', '+261 34 16 417 12', 'revvictor620@gmail.com', 4, 1),
('RAKOTOARINORO', 'Tahiriniaina Todisoa', NULL, 'Presbytère', '+261 34 39 187 65', NULL, 4, 1),
('RANDRIAMIRADO', 'Abdon Michel', NULL, 'Presbytère', '+261 38 25 200 16', NULL, 4, 1),
('RAKOTOARISOA', 'Elysa', NULL, 'Presbytère', '+261 34 05 451 34', 'elierakotoarisoa@gmail.com', 4, 1),
('RAHARIJAONA', 'David Helson', NULL, 'Archidiacre', '+261 34 59 797 60', 'revdave@gmail.com', 2, 1),
('RAKOTO', 'Albert Frédéric', NULL, 'Presbytère', '+261 34 06 387 51', 'rakotoalbertfrederic@gmail.com', 4, 1),
('RAKOTOARISOA', 'Jeannot', NULL, 'Archidiacre', '+261 34 74 849 02', 'revjeannorak@gmail.com', 2, 1),
('RANAIVOARISON', 'Tojonirina Christien', NULL, 'Presbytère', '+261 34 89 019 84', NULL, 4, 1),
('RAKOTONDRATSIMBA', 'Solofo Jean José', NULL, 'Presbytère', '+261 34 93 035 12', 'revjoserakotondratsimba@gmail.com', 4, 1),
('RASOLOMAMPIONONA', 'Jean Albert', NULL, 'Presbytère', '+261 34 61 894 32', NULL, 4, 1),
('RAZAKARIHASY', 'Solofonirina Olivier', NULL, 'Doyen', '+261 34 29 578 83', 'razakariasysolofonirina@gmail.com', 3, 1),
('RABEMANANJARA', 'Micka Dieu Rolland', NULL, 'Presbytère', '+261 34 16 517 00', 'rabemananjaramicka724@gmail.com', 4, 1),
('RAKOTONIRINA', 'Hasina Fanantenantsoa', NULL, 'Presbytère', '+261 38 11 473 70', NULL, 4, 1),
('RAVALOSOA', 'Jean Roger', NULL, 'Presbytère', '+261 34 10 420 53', 'ravalosoajeanroger@gmail.com', 4, 1),
('RANDRIAMIALINARIVO', 'Tanjoniaina Fevriezido', NULL, 'Diacre', '+261 34 33 011 74', NULL, 6, 1),
('RAKOTONANDRIANINA', 'Mahery Angelin', NULL, 'Presbytère', '+261 34 16 708 08', NULL, 4, 1),
('RANDRIANARIMANANA', 'Jean Richard Vernon', NULL, 'Presbytère', '+261 34 41 122 67', 'ranvernon25@gmail.com', 4, 1),
('RANAIVO', 'Georges', NULL, 'Presbytère', NULL, NULL, 4, 1),
('RANIVOSON', 'Herinjaka Parfin', NULL, 'Presbytère', '+261 34 76 796 21', 'parfinranivoson@gmail.com', 4, 1),
('RAKOTOARIMALALA', 'Andonirina', NULL, 'Presbytère', '+261 38 50 040 72', NULL, 4, 1),
('RANDRIANANTOANDRO', 'Thomas Lezoma', NULL, 'Doyen', '+261 34 10 156 64', NULL, 3, 1),
('RAKOTOMALALA', 'Onimahery Tahiry', NULL, 'Presbytère', '+261 34 24 802 13', NULL, 4, 1),
('RANDRIANARISOA', 'Solofiniaina', NULL, 'Presbytère', '+261 34 24 652 21', 'revsoloniaina@gmail.com', 4, 1),
('RAMBOLANIRINA', 'Charles', NULL, 'Diacre', '+261 34 12 100 91', NULL, 6, 1),
('RAKOTONDRAZANANY', 'PHilibert', NULL, 'Presbytère', '+261 34 99 381 09', NULL, 4, 1),
('RAMARO', 'Elson Fidéle', NULL, 'Doyen', '+261 34 69 382 19', 'elsonfidele@gmail.com', 3, 1),
('RABEMANANJARA', 'Jean', NULL, 'Presbytère', '+261 34 80 335 23', NULL, 4, 1),
('RAKOTONIAINA', 'Georges', NULL, 'Presbytère', '+261 34 20 411 28', NULL, 4, 1),
('RANAIVOSOA', 'Soloniaina Dimbisoa Marcellin', NULL, 'Presbytère', '+261 34 59 172 62', NULL, 4, 1),
('RENIDY', 'Jean François', NULL, 'Diacre', '+261 34 39 117 24', NULL, 6, 1),
('RAKOTONINDRIANA', 'Herimanantsoa Jacky', NULL, 'Presbytère', '+261 34 39 994 22', 'herimanantsoajacky@gmail.com', 4, 1),
('RANAIVOARISOA', 'Olivaniaina', NULL, 'Presbytère', '+261 38 54 110 33', 'reverendoliva@gmail.com', 4, 1),
('RAMANDIMBISOA', 'Richard Rémi', NULL, 'Doyen', '+261 38 29 566 50', NULL, 3, 1),
('RAMANANARIVO', 'Tojoniaina Michel', NULL, 'Presbytère', '+261 34 94 682 62', 'revtojoniainamichel@gmail.com', 4, 1),
('RANAIVOARIVELO', 'Vonjisoa Tahiana', NULL, 'Presbytère', '+261 34 39 348 17', 'revranaivoarivelo@yahoo.fr', 4, 1),
('RANDRIANARIVELO', 'Solofomanotrona', NULL, 'Presbytère', '+261 34 64 758 89', 'revrsolofom@gmail.com', 4, 1),
('ANDRIAMAHENO', 'Robison Emira', NULL, 'Presbytère', '+261 34 28 169 52', 'rrevemira@yahoo.com', 4, 1),
('RAKOTOARISON', 'Solofoniaina Ernest', NULL, 'Presbytère', '+261 34 79 125 41', 'rakotoarisonsoloniainaernest@gmail.com', 4, 1),
('RANDRIANJATO', 'Rova Vahatraina Passisclin', NULL, 'Diacre', '+261 34 33 263 13', NULL, 6, 1),
('ANDRIAMANAITRASOA', 'Jean Tsinampoizina', NULL, 'Diacre', '+261 34 24 920 57', 'andriamanaitrasoa1993@gmail.com', 6, 1),
('RAKOTONDRAZAFY', 'Nasoloniaina Mamy', NULL, 'Diacre', '+261 34 08 198 56', NULL, 6, 1),
('RAMENJASOA', 'Solofoniaina Jean Rico', NULL, 'Diacre', '+261 34 39 224 19', NULL, 6, 1),
('ANDRIAMANDIMBY', 'Eddison', NULL, 'Diacre', '+261 34 91 587 60', NULL, 6, 1),
('RANAIVOSOA', 'Nirina Alexis', NULL, 'Diacre', '+261 34 90 900 64', NULL, 6, 1),
('RABENARIVO', 'Mamy Hery Tiavina', NULL, 'Diacre', '+261 34 99 673 53', NULL, 6, 1),
('RANDRIATSAMIMANANA', 'Hanitrarivo Yves', NULL, 'Diacre', '+261 34 24 586 59', NULL, 6, 1),
('NOMENJANAHARY ZAKARIASY', 'Todd Michel', NULL, 'Diacre', '+261 34 53 570 13', NULL, 6, 1),
('RAOILY', 'Herzo Mamy', NULL, 'Presbytère', '+261 34 16 790 66', 'revzo@yahoo.fr', 4, 1);

INSERT INTO public.utilisateur (nom_utilisateur, mot_de_passe, actif, clerge_id) VALUES
('admin.import', '$2a$10$6t16IiXI21pL4UUOraJXxuq4HgppB/W8DqwZnZt6CiBYFeIHwViEO', true, 1);

INSERT INTO public.diocese (nom, carte_qgis, presentation, coordonnees, responsable_id, etat) VALUES
('DIOSESY ANTANANARIVO', NULL, NULL, NULL, 2, 1);

INSERT INTO public.region (nom, carte_qgis, diocese_id, responsable_id, etat) VALUES
('arsidikoneria afovoany', NULL, 1, 45, 1),
('arsidikoneria andrefana', NULL, 1, 47, 1),
('arsidiakoneria atsinanana', NULL, 1, NULL, 1);

INSERT INTO public.district (nom, carte_qgis, region_id, responsable_id, etat) VALUES
('AMBANIDIA', NULL, 3, 3, 1),
('AMBATOHARANANA', NULL, 1, 9, 1),
('AMBATONDRAZAKA', NULL, 3, 15, 1),
('ANKADIFOTSY', NULL, 3, 22, 1),
('ANOSIBE AN''ALA', NULL, 3, 28, 1),
('ANOSIZATO', NULL, 1, 33, 1),
('ANTSIRABE', NULL, 2, 39, 1),
('AVARATRANJOMA', NULL, 1, 45, 1),
('KATEDRALY', NULL, 2, 47, 1),
('MAHITSY', NULL, 1, 51, 1),
('MIANDRARIVO', NULL, 2, 61, 1),
('RAMAINANDRO', NULL, 2, 66, 1),
('TSIROANOMANDIDY', NULL, 2, 73, 1);

INSERT INTO public.paroisse (nom, carte_qgis, district_id, responsable_id, etat) VALUES
('AMBANIDIA', NULL, 1, 3, 1),
('AMBOHIMANGAKELY', NULL, 1, 6, 1),
('ANKADIEFAJORO', NULL, 1, 7, 1),
('MANOHISOA', NULL, 1, 8, 1),
('AMBATOHARANANA', NULL, 2, 10, 1),
('AMBOATANY', NULL, 2, 13, 1),
('AMBOHIMARINA', NULL, 2, 9, 1),
('ANTANETIBE', NULL, 2, 11, 1),
('BELANITRA', NULL, 2, 12, 1),
('MALAZA', NULL, 2, 14, 1),
('AMBATONDRAZAKA', NULL, 3, 15, 1),
('ANDREBA-GARA', NULL, 3, 17, 1),
('MAHATSINJO', NULL, 3, 18, 1),
('MORAMANGA', NULL, 3, 19, 1),
('AMBANITSENA', NULL, 4, 21, 1),
('ANKADIFOTSY', NULL, 4, 22, 1),
('AMBINANINDRANO', NULL, 5, 25, 1),
('AMBOHITSARA', NULL, 5, 26, 1),
('ANOSIBE AN’ALA', NULL, 5, 28, 1),
('FIADANANA', NULL, 5, 30, 1),
('MAHELA II', NULL, 5, 31, 1),
('ANATIHAZO', NULL, 6, 32, 1),
('ANJANAMINOVOLA', NULL, 6, 33, 1),
('ANOSIZATO', NULL, 6, 34, 1),
('ANTRAFONOMBY', NULL, 6, 36, 1),
('FIADANANA (ANOSIZATO)', NULL, 6, 37, 1),
('MORARANO', NULL, 6, 38, 1),
('ANKAZOMIRIOTRA', NULL, 7, 43, 1),
('ANTANIMENABE', NULL, 7, 42, 1),
('ANTSIRABE', NULL, 7, 39, 1),
('FARATSIHO', NULL, 7, 40, 1),
('FARAVOHITRA', NULL, 7, 41, 1),
('ARIVONIMAMO', NULL, 8, 44, 1),
('AVARATRANJOMA', NULL, 8, 45, 1),
('KATEDRALY', NULL, 9, 47, 1),
('AMPAHIMANGA', NULL, 10, 57, 1),
('ANJAZAFOHY', NULL, 10, 50, 1),
('ANKADINDRAVOLA', NULL, 10, 51, 1),
('ANKAZOBE', NULL, 10, 52, 1),
('IALANANA', NULL, 10, 54, 1),
('MAHITSY', NULL, 10, 56, 1),
('TSARAHONENANA', NULL, 10, 58, 1),
('AMBOLONTSANGANA', NULL, 11, 59, 1),
('MANARINTSOA', NULL, 11, 60, 1),
('MIANDRARIVO', NULL, 11, 61, 1),
('AVARADRANO', NULL, 11, 62, 1),
('AMBATOFOTSY', NULL, 12, 68, 1),
('AMBOHITRAIVO', NULL, 12, 63, 1),
('ANDRANONANAHARY', NULL, 12, 67, 1),
('AVARATRAKOLAHY', NULL, 12, 65, 1),
('RAMAINANDRO', NULL, 12, 66, 1),
('ANTOBY', NULL, 13, 72, 1),
('MAHASOLO', NULL, 13, 69, 1),
('SOAVINANDRINA', NULL, 13, 71, 1),
('TSIROANOMANDIDY', NULL, 13, 73, 1);

INSERT INTO public.eglise (nom, adresse, localisation, historique, lien_facebook, paroisse_id, responsable_id, etat) VALUES
('EEM Santa Petera Ambanidia', NULL, '0101000020E6100000E4F4F57CCDC447403D7FDAA84EEB32C0', NULL, NULL, 1, 3, 1),
('EEM Santa Jaona Ambohimanambola', NULL, '0101000020E61000005DF92CCF83CD47400B96EA025EF232C0', NULL, NULL, 1, 5, 1),
('EEM Santa Jaona Ambohimangakely', NULL, '0101000020E610000022A64412BDCC4740336FD575A8E632C0', NULL, 'https://web.facebook.com/eemsantajaona', 2, 6, 1),
('EEM Santa Marka Antsahatsiresy', NULL, '0101000020E6100000A359D93EE4C747408F1CE90C8CD432C0', NULL, NULL, 2, 6, 1),
('EEM Santa Barnabasy Ankadiefajoro', NULL, '0101000020E610000005323B8BDECF4740137D3ECA88CB32C0', NULL, NULL, 3, 7, 1),
('EEM Santa Petera Ambatomalaza', NULL, '0101000020E6100000CA1B60E63BD447401C261AA4E0C532C0', NULL, NULL, 3, 7, 1),
('EEM Santa Andrea Ankadivoribe', NULL, '0101000020E61000003B014D840DCD47401021AE9CBDBB32C0', NULL, NULL, 3, 7, 1),
('EEM Santa Lioka Ambodirano', NULL, '0101000020E6100000D1217024D0D4474019C748F608C932C0', NULL, NULL, 3, 7, 1),
('EEM Santa Rehetra Manohisoa', NULL, '0101000020E6100000A0C6BDF90DD547406ABC749318D832C0', NULL, 'https://web.facebook.com/profile.php?id=61568990462538', 4, 8, 1),
('EEM tsy manantsiny Tsararay', NULL, '0101000020E6100000115322895ED2474065389ECF80D632C0', NULL, 'https://web.facebook.com/tsararay', 4, 8, 1),
('EEM Santa Paoly Andranomanjaka', NULL, '0101000020E6100000D4EE5701BED34740B6F292FFC9D332C0', NULL, NULL, 4, 8, 1),
('EEM Santa Josefa Ambohijanaka', NULL, '0101000020E610000016A5846055D147403C84F1D3B8D732C0', NULL, 'https://web.facebook.com/profile.php?id=100083834852525', 4, 8, 1),
('EEM Santa Paoly Ambatoharanana', NULL, '0101000020E6100000FD851E317AC24740F44D9A0645C332C0', NULL, NULL, 5, 10, 1),
('EEM Santa Laurent Mahatsindry', NULL, '0101000020E6100000F8DF4A766CC247402F89B3226ABE32C0', NULL, NULL, 5, 10, 1),
('EEM Santa Mikaela Amboatany', NULL, '0101000020E610000010255AF278C44740FD4E93196FC332C0', NULL, 'https://web.facebook.com/profile.php?id=100068867876299', 6, 13, 1),
('EEM Imanoela Antandrokomby Ambohimanga Rova', NULL, '0101000020E610000010CB660E49C7474041D47D0052C332C0', NULL, NULL, 6, 13, 1),
('EEM Santa Jakoba Antanetikely', NULL, '0101000020E610000020D3DA34B6C34740156F641EF9BF32C0', NULL, NULL, 6, 13, 1),
('EEM Santa Bartolomeo Ambohimarina', NULL, '0101000020E6100000881057CEDEBF47402FE1D05B3CC832C0', NULL, NULL, 7, 9, 1),
('EEM Trinite Masina Ambodifasina', NULL, '0101000020E6100000FEB968C878C2474089230F4416CD32C0', NULL, NULL, 7, 9, 1),
('EEM Andro Niakarana Ankadimbazimba', NULL, '0101000020E6100000E42EC214E5C04740C25087156EC532C0', NULL, NULL, 7, 9, 1),
('EEM Santa Jakoba Ambohidava', NULL, '0101000020E6100000BF45274BADBF4740EC89AE0B3FC432C0', NULL, NULL, 7, 9, 1),
('EEM Trinite masina antanetibe zazamanga', NULL, '0101000020E610000056D5CBEF34BD47407F87A2409FA832C0', NULL, NULL, 8, 11, 1),
('EEM Santa Lioka Ankafotra', NULL, '0101000020E6100000FC6D4F90D8BA47407920B24813AB32C0', NULL, NULL, 8, 11, 1),
('EEM Santa Petera ambohimahiratra', NULL, '0101000020E6100000BF9EAF592EB9474020990E9D9EA332C0', NULL, NULL, 8, 11, 1),
('EEM Amparihy miarinarivo', NULL, '0101000020E6100000320395F1EFBD4740FCA9F1D24DA632C0', NULL, NULL, 8, 11, 1),
('EEM Santa Lioka Belanitra', NULL, '0101000020E61000003A419B1C3EBF4740F75AD07B63C032C0', NULL, NULL, 9, 12, 1),
('EEM Santa Marka Ambalamasina', NULL, '0101000020E6100000E204A6D3BAB947402C0E677E35BF32C0', NULL, NULL, 9, 12, 1),
('EEM Santa Simona sy Santa Joda Mananjara', NULL, '0101000020E61000009D499BAA7BBC4740617138F3ABBD32C0', NULL, NULL, 9, 12, 1),
('EEM Antanetibe IV-Ambohibarikely', NULL, NULL, 'vondrom-bavaka', NULL, 9, 12, 1),
('EEM Santa Simona sy Joda Malaza', NULL, '0101000020E6100000ACE0B721C6C54740C0E8F2E670CD32C0', NULL, NULL, 10, 14, 1),
('EEM Santa Barnabasy Mahatsinjo', NULL, '0101000020E6100000FCFCF7E0B5C34740D8D47954FCC732C0', NULL, NULL, 10, 14, 1),
('EEM Santa Jakoba Ambatondrazaka', NULL, '0101000020E610000075E5B33C0F36484043AD69DE71D231C0', NULL, NULL, 11, 15, 1),
('EEM Santa Mikaely Ambohidava Manakambahiny', NULL, '0101000020E6100000780DFAD2DB294840EAE923F087D731C0', NULL, NULL, 11, 15, 1),
('EEM Mahatsinjo Andilanomby', NULL, '0101000020E6100000138255F5F2294840CFBF5DF6EBD231C0', NULL, NULL, 11, 15, 1),
('EEM Amboasary Gara', NULL, '0101000020E6100000348639419B2248403E3F8C101E7132C0', NULL, NULL, 11, 16, 1),
('EEM Santa Petera Andreba Gara', NULL, '0101000020E61000006494675E0E414840C1E61C3C13A231C0', NULL, 'https://web.facebook.com/profile.php?id=61596433880427&locale=fr_FR', 12, 17, 1),
('EEM Santa Bartolomeo Andranomena', NULL, '0101000020E61000004E98309A9543484069C70DBF9B8A31C0', NULL, NULL, 12, 17, 1),
('EEM Santa Matio Kaloara', NULL, '0101000020E61000009BAC510FD14A48402EC72B103D7D31C0', NULL, NULL, 12, 17, 1),
('EEM Santa Mikaely Lohafasika', NULL, '0101000020E61000003082C64CA24648403E59315C1D9C31C0', NULL, NULL, 12, 17, 1),
('EEM Trinite masina Mahatsinjo', NULL, '0101000020E6100000CF328B506C1548401DCC26C0B0C831C0', NULL, NULL, 13, 18, 1),
('EEM Santa Paoly Manakambahiny', NULL, '0101000020E610000089B2B794F32548402DD2C43BC0DB31C0', NULL, NULL, 13, 18, 1),
('EEM Santa Paoly Ambohimadera moramanga', NULL, '0101000020E61000004033880FEC1C48408A1C226E4EF132C0', NULL, 'https://web.facebook.com/profile.php?id=61575126874409&locale=fr_FR', 14, 19, 1),
('EEM Anosimalaza Vodiriana', NULL, '0101000020E61000007768588CBA02484019E42EC214FD32C0', NULL, NULL, 14, 19, 1),
('EEM Ampasipotsy Mandilaza VB', NULL, '0101000020E61000006A166877480348409ACC785BE9B132C0', NULL, NULL, 14, 20, 1),
('EEM Santa Petera Ambanitsena', NULL, '0101000020E6100000A46C91B41BDF4740473EAF78EA8532C0', NULL, NULL, 15, 21, 1),
('EEM Santa Mikaely Antenetibe Nord', NULL, '0101000020E61000008315A75A0BDF47403108AC1C5A9C32C0', NULL, NULL, 15, 21, 1),
('EEM Trinite Masina Ampetsapetsa', NULL, '0101000020E61000009622F94A20E147406823D74D298B32C0', NULL, NULL, 15, 21, 1),
('EEM Ambohibary', NULL, '0101000020E6100000F566D47C95DA4740FCC22B499E7B32C0', 'vondrom-bavaka', NULL, 15, 21, 1),
('EEM Vohitrarivo', NULL, '0101000020E6100000DA01D71533DC474047ACC5A7008832C0', 'vondrom-bavaka', NULL, 15, 21, 1),
('EEM Santa Filipo Santa Jakoba Ankadifotsy', NULL, '0101000020E6100000804A95287BC3474000CADFBDA3E632C0', NULL, 'https://web.facebook.com/eemankadifotsy/?locale=fr_FR', 16, 22, 1),
('EEM Santa Lioka Betsimizara Anjozorobe', NULL, '0101000020E6100000677E350708F047401E54E23AC66D32C0', NULL, NULL, 16, 24, 1),
('EEM Santa Lioka Ambinanindrano', NULL, '0101000020E610000023DBF97E6A304840ED647094BC7A33C0', NULL, NULL, 17, 25, 1),
('EEM Santa Jakoba Valahivoka', NULL, '0101000020E610000087DC0C37E02F4840B891B245D27233C0', NULL, NULL, 17, 25, 1),
('EEM Santa Tomasy Androrangavola', NULL, '0101000020E6100000D4D4B2B5BE2C48403BC780ECF57633C0', NULL, NULL, 17, 25, 1),
('EEM Anosikely', NULL, '0101000020E6100000BBB4E1B034344840F58590F3FE7733C0', NULL, NULL, 17, 25, 1),
('EEM Ambodimerana', NULL, '0101000020E61000008C31B08EE3354840B1E07EC0036F33C0', NULL, NULL, 17, 25, 1),
('EEM Ambatolongo', NULL, '0101000020E6100000A47213B534354840AC394030476B33C0', 'vondrom-bavaka', NULL, 17, 25, 1),
('EEM Santa Matio Apostoly Maromitety', NULL, '0101000020E6100000064CE0D6DD3448408E588B4F016433C0', NULL, NULL, 17, 25, 1),
('EEM Santa Marka Ambalatenina', NULL, '0101000020E610000059A31EA2D12D484007D3307C446433C0', NULL, NULL, 17, 25, 1),
('EEM Sahamivaona', NULL, '0101000020E610000011001C7BF634484012F6ED24228033C0', 'vondrom-bavaka', NULL, 17, 25, 1),
('EEM analatsara', NULL, '0101000020E61000007E74EACA67394840A8E15B58378633C0', NULL, NULL, 17, 25, 1),
('EEM tratramarina', NULL, '0101000020E6100000B62FA017EE264840BA6587F8877D33C0', 'vondrom-bavaka', NULL, 17, 25, 1),
('EEM anjinjabe vb', NULL, '0101000020E61000001D588E90813248407DCA3159DC6733C0', NULL, NULL, 17, 25, 1),
('EEM Santa Lioka Ambohitsara', NULL, '0101000020E6100000BED9E6C6F40848407250C24CDB8733C0', NULL, NULL, 18, 26, 1),
('EEM Santa Simona sy Joda Ampasimazava', NULL, '0101000020E61000001F2BF86D88074840AB967494838533C0', NULL, NULL, 18, 26, 1),
('EEM Andavananavy', NULL, '0101000020E6100000486C770FD00D484038DA71C3EF8233C0', NULL, NULL, 18, 26, 1),
('EEM Ambohimanakana Morarano', NULL, '0101000020E610000009FB7612110A4840809D9B36E38C33C0', NULL, NULL, 18, 26, 1),
('EEM Ambalaomby', NULL, '0101000020E6100000FA6184F068FB4740745DF8C1F9BC33C0', 'vondrom-bavaka', NULL, 18, 26, 1),
('EEM Santa Marka Andonabe', NULL, '0101000020E6100000F54BC45BE7FF4740FC010F0C208033C0', NULL, NULL, 18, 27, 1),
('EEM Tsaravinany', NULL, '0101000020E610000065A54929E8FE4740A41820D1047E33C0', 'vondrom-bavaka', NULL, 18, 26, 1),
('EEM Ambohimandroso', NULL, '0101000020E61000003D2CD49AE6FF47408410902FA17A33C0', NULL, NULL, 18, 26, 1),
('EEM Santa Rehetra Ambohimanjaka', NULL, '0101000020E61000005709168733FF47401EF98381E77633C0', NULL, NULL, 18, 26, 1),
('EEM Androrangasoa', NULL, '0101000020E61000008B54185B08FE4740F224E99AC97F33C0', 'vondrom-bavaka', NULL, 18, 26, 1),
('EEM Ambodiazovelona', NULL, '0101000020E610000093C6681D5501484058C51B99478633C0', NULL, NULL, 18, 26, 1),
('EEM ''Ampasimaneva-Mangoro', NULL, '0101000020E6100000CEDF844204084840CDE9B298D86433C0', NULL, NULL, 18, 26, 1),
('EEM Abela sy ny martiora malagasy Anosibe An''ala', NULL, '0101000020E61000002E73BA2C261A48402E742502D56F33C0', NULL, NULL, 19, 28, 1),
('EEM Mahela1', NULL, '0101000020E6100000C005D9B27C17484074CFBA46CB5D33C0', NULL, NULL, 19, 28, 1),
('EEM Santa mikaely sy ny anjely rehetra Ambodivona', NULL, '0101000020E610000061545227A01B48407EFFE6C5896733C0', NULL, NULL, 19, 28, 1),
('EEM Santa rehetra Andranotapaka', NULL, '0101000020E610000076C58CF0F61A484020EBA9D5576B33C0', NULL, NULL, 19, 28, 1),
('EEM Santa Rehetra Ampandroatraka', NULL, '0101000020E61000007C26FBE7692448407A6F0C01C06933C0', NULL, NULL, 19, 28, 1),
('EEM Faravohitra', NULL, '0101000020E61000009E9ACB0D861C484099A0866F616133C0', NULL, NULL, 19, 28, 1),
('EEM Maromby', NULL, '0101000020E6100000AD86C43D961A4840FD6A0E10CC7933C0', NULL, NULL, 19, 28, 1),
('EEM Antenimbe', NULL, '0101000020E6100000D769A4A5F22048406CB07092E66F33C0', 'vondrom-bavaka', NULL, 19, 28, 1),
('EEM Ambohibary PK47', NULL, '0101000020E6100000DC80CF0F231C4840BEC11726534533C0', NULL, NULL, 19, 29, 1),
('EEM Fanantenana', NULL, '0101000020E6100000F7EAE3A1EF204840787E5182FE4633C0', NULL, NULL, 19, 29, 1),
('EEM Trinite Masina Volavandana', NULL, '0101000020E6100000C5E57805A21B4840A2B5A2CD713E33C0', NULL, NULL, 19, 29, 1),
('EEM Andranomena', NULL, '0101000020E6100000077C7E182114484029CB10C7BA4833C0', NULL, NULL, 19, 29, 1),
('EEM Santa Barnabasy Fiadanana', NULL, '0101000020E6100000CC6262F3711B48408E76DCF0BBAD33C0', NULL, NULL, 20, 30, 1),
('EEM trinite masina Ambohimiadana', NULL, '0101000020E6100000EB1C03B2D71B4840825660C8EAA633C0', NULL, NULL, 20, 30, 1),
('EEM santa mikaely Maromitety', NULL, '0101000020E610000024EEB1F4A11B4840FFE6C589AF9E33C0', NULL, NULL, 20, 30, 1),
('EEM Ambodimanga', NULL, '0101000020E6100000D388997D1E234840069E7B0F97A433C0', NULL, NULL, 20, 30, 1),
('EEM Fenoarivo', NULL, '0101000020E61000009B1BD31396244840F775E09C119533C0', NULL, NULL, 20, 30, 1),
('EEM santa filipo santa jakoba Niarovana', NULL, '0101000020E61000006DAB59677C2148404CE3175E49B633C0', NULL, NULL, 20, 30, 1),
('EEM ambodimerana vb', NULL, '0101000020E61000004B051555BF2048400A100533A69833C0', NULL, NULL, 20, 30, 1),
('EEM Santa Lioka Longozabe', NULL, '0101000020E61000002063EE5A421A48409F93DE37BEBE33C0', NULL, NULL, 20, 30, 1),
('EEM Santa Petera Ambodinivato', NULL, '0101000020E61000006553AEF02E174840D8BB3FDEABC633C0', NULL, NULL, 20, 30, 1),
('EEM Ambodiarakely', NULL, '0101000020E610000085B18520071D4840D55B035B25C833C0', NULL, NULL, 20, 30, 1),
('EEM Morarano', NULL, '0101000020E6100000E9B5D95889114840DF3653211EC533C0', NULL, NULL, 20, 30, 1),
('EEM Santa Rehetra Mahela2', NULL, '0101000020E6100000B554DE8E703E484010751F80D47E33C0', NULL, NULL, 21, 31, 1),
('EEM Fiadanana2', NULL, '0101000020E6100000E4839ECDAA3F48407FBC57AD4C8833C0', NULL, NULL, 21, 31, 1),
('EEM Santa Jaona Ambodinonoka', NULL, '0101000020E610000085436FF1F042484084A0A3552D7D33C0', NULL, NULL, 21, 31, 1),
('EEM Ambodivoara', NULL, '0101000020E6100000FEBAD39D27404840880E8123817E33C0', NULL, NULL, 21, 31, 1),
('EEM Manarantsandry', NULL, '0101000020E61000003D450E11373D4840C2DD59BBED6A33C0', NULL, NULL, 21, 31, 1),
('EEM Santa Jakoba Andranonaomby', NULL, '0101000020E61000001822A7AFE73F484015E5D2F8856F33C0', NULL, NULL, 21, 31, 1),
('EEM Volove', NULL, '0101000020E6100000C173EFE1923F4840E7357689EAA533C0', NULL, NULL, 21, 31, 1),
('EEM Santa Stefana Anatihazo', NULL, '0101000020E6100000AFCE31207BC14740F4F8BD4D7FEA32C0', NULL, NULL, 22, 32, 1),
('EEM Santa Jaona Mpanao Batisa Anjanaminovola', NULL, '0101000020E610000055DB4DF04DBB4740D498107349ED32C0', NULL, NULL, 23, 33, 1),
('EEM Santa Filipo Santa Jakoba Anosizato', NULL, '0101000020E6100000A9177C9A93BF4740D94125AE63F032C0', NULL, NULL, 24, 34, 1),
('EEM SOAVINA', NULL, '0101000020E61000009D81919735C1474009168733BFF632C0', NULL, 'https://web.facebook.com/profile.php?id=61577209942669', 24, 35, 1),
('EEM Santa Rehetra Antrafonomby', NULL, '0101000020E61000001AC05B2041BD47401F1494A295E732C0', NULL, NULL, 25, 36, 1),
('EEM Santa Mikaely Mandrosoa', NULL, '0101000020E61000000DA7CCCD37BE47403C139A2496E832C0', NULL, NULL, 25, 36, 1),
('EEM Santa Matio Fiadanana', NULL, '0101000020E610000074CFBA46CBB147405455682096E532C0', NULL, NULL, 26, 37, 1),
('EEM Trinite Masina Ambohidrazana', NULL, '0101000020E6100000A9F7544E7BB64740D49E927362EF32C0', NULL, 'https://web.facebook.com/profile.php?id=61582411050044', 26, 37, 1),
('EEM Santa Petera Ambatolava', NULL, '0101000020E6100000AE2D3C2F15AB4740B77EFACF9AE332C0', NULL, NULL, 26, 37, 1),
('EEM Santa Lioka Morarano', NULL, '0101000020E61000003EB48F15FCB84740A3B1F677B60333C0', NULL, NULL, 27, 38, 1),
('EEM Santa Mikaely sy ny Anjely rehetra Androhibe', NULL, '0101000020E6100000008DD2A57FBB4740DE58501894FD32C0', NULL, NULL, 27, 38, 1),
('EEM Ankazomiriotra', NULL, '0101000020E6100000C7D63384634447406A8995D1C8A733C0', NULL, NULL, 28, 43, 1),
('EEM Santa Laurent Ambohimanga', NULL, '0101000020E6100000C32D1F4949414740213D450E116F33C0', NULL, NULL, 28, 43, 1),
('EEM Ambatofotsy', NULL, '0101000020E61000001B67D311C05347402FA2ED98BA8733C0', NULL, NULL, 28, 43, 1),
('EEM Santa Maria Virjina Antanimenabe', NULL, '0101000020E610000071033E3F8C964740A6423C122F8733C0', NULL, NULL, 29, 42, 1),
('EEM Santa Lioka Ampanazava', NULL, '0101000020E610000056BC9179E495474012BF620D178133C0', NULL, NULL, 29, 42, 1),
('EEM Santa Jaona Evanjelista Ambohitrombalahy', NULL, '0101000020E610000086E3F90CA89947401C0A9FAD838333C0', NULL, NULL, 29, 42, 1),
('EEM Santa Mikaely Antsirabe', NULL, '0101000020E6100000B72407EC6A84474087BF266BD4DF33C0', NULL, NULL, 30, 39, 1),
('EEM Ambohibary', NULL, '0101000020E61000005D6F9BA91093474029CC7B9C69A233C0', NULL, NULL, 30, 39, 1),
('EEM Santa Andrea Faratsiho', NULL, '0101000020E6100000A9BF5E61C179474003EFE4D3636733C0', NULL, 'https://web.facebook.com/profile.php?id=61579844471843', 31, 40, 1),
('EEM Trinite Masina Ambondrona', NULL, '0101000020E610000022C7D633846F47406090F469155D33C0', NULL, NULL, 31, 40, 1),
('EEM Tsarafaritra', NULL, '0101000020E61000005D8940F50F6E474001FBE8D4955733C0', NULL, NULL, 31, 40, 1),
('EEM Dango', NULL, '0101000020E6100000BDAC8905BE6C4740E481C8224D4833C0', NULL, NULL, 31, 40, 1),
('EEM Santa Jakoba Faravohitra', NULL, '0101000020E610000060B1868BDC8147409031772D217B33C0', NULL, NULL, 32, 41, 1),
('EEM Santa Jaona Mpanao Batisa Kianjasoa', NULL, '0101000020E610000022AB5B3D278547409B3A8F8AFF7733C0', NULL, NULL, 32, 41, 1),
('EEM Imanoela Avarabonga', NULL, '0101000020E61000005DC2A1B778844740707D586FD48E33C0', NULL, NULL, 32, 41, 1),
('EEM Santa Lioka Arivonimamo', NULL, '0101000020E61000001DCA5015539747408A73D4D1710133C0', NULL, NULL, 33, 44, 1),
('EEM Santa Andrea Imerintsiatosika', NULL, '0101000020E610000066F50EB743A94740008DD2A57FF932C0', NULL, NULL, 33, 44, 1),
('EEM Santa Mikaely Miarinarivo', NULL, '0101000020E6100000FEB8FDF2C9744740CD22145B41F332C0', NULL, NULL, 33, 44, 1),
('EEM Trinite Masina Papango', NULL, '0101000020E61000003A75E5B33CAB4740191BBAD91FF432C0', NULL, NULL, 33, 44, 1),
('Ambohitsitakatra (an-trano)', NULL, NULL, NULL, NULL, 33, 44, 1),
('EEM Trinite Masina Avaratranjoma', NULL, '0101000020E6100000E197FA7953C347405C1B2AC6F9E732C0', NULL, 'https://web.facebook.com/avaratranjoma.eem?locale=fr_FR', 34, 45, 1),
('EEM Katedraly Santa Laurent Ambohimanoro', NULL, '0101000020E61000009C16BCE82BC4474017F19D98F5EA32C0', NULL, 'https://web.facebook.com/profile.php?id=61557431234540', 35, 47, 1),
('EEM Amboanjobe', NULL, '0101000020E610000047AAEFFCA2C24740F302ECA3530733C0', 'vondrom-bavaka', NULL, 35, 47, 1),
('EEM Santa MAtio Ambatolampy', NULL, '0101000020E61000005CACA8C134B84740AB21718FA55F33C0', NULL, NULL, 35, 49, 1),
('EEM Santa Barnabasy Andriambilany', NULL, '0101000020E6100000B9A5D590B8BB47407AAA436E865333C0', NULL, NULL, 35, 49, 1),
('EEM Santa Petera Ampahimanga', NULL, '0101000020E6100000C13A8E1F2AA54740166D8E739BC432C0', NULL, NULL, 36, 57, 1),
('EEM Trinite Masina Andrianjoky', NULL, '0101000020E61000008A027D224FA847409911DE1E84C432C0', NULL, NULL, 36, 57, 1),
('EEM Santa Mikaely sy ny anjely rehetra Bemasoandro', NULL, '0101000020E61000004DA3C9C518A447408F8B6A1151BC32C0', NULL, NULL, 36, 57, 1),
('EEM Abela sy ny maritiora malagasy Ambohipiainana', NULL, '0101000020E61000009BC937DBDCA447402C45F29540CE32C0', NULL, NULL, 36, 57, 1),
('EEM Santa Petera Anjazafohy', NULL, '0101000020E610000086730D3334B84740AB5E7EA7C9CC32C0', NULL, NULL, 37, 50, 1),
('EEM Santa Bartolomeo Antsampanimahazo', NULL, '0101000020E61000009A27D714C8B647401DE6CB0BB0CB32C0', NULL, NULL, 37, 50, 1),
('EEM Santa Lioka Antangirika', NULL, '0101000020E610000037177FDB13B6474087DD770C8FC132C0', NULL, NULL, 37, 50, 1),
('EEM Trinite Masina Ankadindravola', NULL, '0101000020E6100000F0181EFB59BE4740D542C9E4D4D232C0', NULL, 'https://web.facebook.com/profile.php?id=61590440176736', 38, 51, 1),
('EEM Santa Mikaela Talatamaty', NULL, '0101000020E6100000C30FCEA78EBB47401E37FC6EBAD532C0', NULL, NULL, 38, 51, 1),
('EEM Santa Mikaela Ankazobe', NULL, '0101000020E6100000A915A6EF358E4740DA01D715335232C0', NULL, NULL, 39, 52, 1),
('EEM Trinite Masina Mahatsinjo Maevatanana', NULL, '0101000020E6100000180B43E4F481474094F7713447BE31C0', NULL, NULL, 39, 53, 1),
('EEM Mahazina', NULL, '0101000020E61000001A4E999B6F864740AC376A85E94332C0', NULL, NULL, 39, 52, 1),
('EEM Santa Lioka Tsarasaotra', NULL, '0101000020E610000088821953B0884740DDEEE53E395E32C0', NULL, NULL, 39, 52, 1),
('EEM Epifany Ialanana', NULL, '0101000020E61000008C14CAC2D7B94740103E9468C9CF32C0', NULL, NULL, 40, 54, 1),
('EEM Santa Marka Tsinjohasina', NULL, '0101000020E6100000AE2990D959B84740062E8F3523CF32C0', NULL, NULL, 40, 54, 1),
('EEM Santa Lioka Mahitsy', NULL, '0101000020E61000008EEA7420EBAB474059897956D2BE32C0', NULL, NULL, 41, 56, 1),
('EEM Santa Matio Morarano', NULL, '0101000020E6100000C4094CA775AF4740CC63CDC820CB32C0', NULL, NULL, 41, 56, 1),
('EEM Santa Marka Marinjina', NULL, '0101000020E61000001D007157AFB047404CFF9254A6BC32C0', NULL, NULL, 41, 56, 1),
('EEM Santa Jaona Ambohimandray', NULL, '0101000020E610000056D28A6F28AE4740E8853B1746C632C0', NULL, NULL, 41, 56, 1),
('EEM Santa Jaona Tsarahonenana', NULL, '0101000020E61000007D40A033699D4740DF37BEF6CCA632C0', NULL, NULL, 42, 58, 1),
('EEM Trinite Masina Andranovelona', NULL, '0101000020E61000005E807D74EAA24740F2EF332E1CA432C0', NULL, NULL, 42, 58, 1),
('EEM Santa Jakoba Sambaina', NULL, '0101000020E6100000601DC70F959447400DC4B299438232C0', NULL, NULL, 42, 58, 1),
('EEM Santa Rehetra Ambolontsangana', NULL, '0101000020E6100000BDAB1E300F6D4740DD7A4D0F0A7233C0', NULL, NULL, 43, 59, 1),
('EEM Santa Bartolomeo Amboangivy', NULL, '0101000020E61000007EE4D6A4DB684740DECA129D656E33C0', NULL, NULL, 43, 59, 1),
('EEM Santa Petera Ambarinomby', NULL, '0101000020E61000005969520ABA614740100533A6606533C0', NULL, NULL, 43, 59, 1),
('EEM Amparihy kely', NULL, '0101000020E6100000F52A323A20654740A8514832AB6F33C0', NULL, NULL, 43, 59, 1),
('EEM Ambatolahy lovasoa', NULL, '0101000020E61000006002B7EEE66D47401F84807C096D33C0', NULL, NULL, 43, 59, 1),
('EEM Santa Paoly Manarintsoa', NULL, '0101000020E6100000FBEAAA402D5C4740CB85CABF967B33C0', NULL, NULL, 44, 60, 1),
('EEM Trinite Masina Fiantsonana', NULL, '0101000020E6100000960A2AAA7E5F47408AE3C0ABE57A33C0', NULL, NULL, 44, 60, 1),
('EEM Tsarazaza maikaky', NULL, '0101000020E610000057790261A75C47401EF98381E78A33C0', NULL, NULL, 44, 60, 1),
('EEM Santa Mikaely Fiadanana', NULL, '0101000020E610000038876BB5875F4740ADC1FBAA5C7C33C0', NULL, NULL, 44, 60, 1),
('EEM Mahazina', NULL, '0101000020E6100000249D819197654740E44BA8E0F07633C0', NULL, NULL, 44, 60, 1),
('EEM Santa Stefana Miandrarivo', NULL, '0101000020E61000007F880D164E60474001F9122A387033C0', NULL, NULL, 45, 61, 1),
('EEM Santa Lioka Miarinarivokely', NULL, '0101000020E610000057AF22A303604740AE8218E8DA6733C0', NULL, NULL, 45, 61, 1),
('EEM Santa Jaona Mariana', NULL, '0101000020E61000000F63D2DF4B5747408C2FDAE3857033C0', NULL, NULL, 45, 61, 1),
('EEM Tsaramandroso', NULL, '0101000020E61000001689096AF85A474089D1730B5D7133C0', NULL, NULL, 45, 61, 1),
('EEM Santa Jaona Mpanao Batisa Avaradrano', NULL, '0101000020E61000006D5853591462474080643A747A6233C0', NULL, NULL, 46, 62, 1),
('EEM Morarano', NULL, '0101000020E6100000C6DFF604895B4740ECDFF599B36233C0', NULL, NULL, 46, 62, 1),
('EEM Tsinjoarivo', NULL, '0101000020E6100000D4282499D55547400F27309DD65D33C0', NULL, NULL, 46, 62, 1),
('EEM Santa Jakoba Antanetibe', NULL, '0101000020E61000009E5DBEF561594740508E0244C16433C0', NULL, NULL, 46, 62, 1),
('EEM Antoby', NULL, '0101000020E61000004C530438BD5F4740FF78AF5A996033C0', NULL, NULL, 46, 62, 1),
('EEM Santa Jaona Ambatofotsy', NULL, '0101000020E6100000F701486DE28C47409CA223B9FC6733C0', NULL, NULL, 47, 68, 1),
('EEM Santa Paoly Ambohiborona', NULL, '0101000020E61000005FB532E1978E47409F76F86BB26633C0', NULL, NULL, 47, 68, 1),
('EEM Santa Jakoba Ambohitraivo', NULL, '0101000020E61000003D49BA66F28547403FA9F6E9784433C0', NULL, NULL, 48, 63, 1),
('EEM Santa Petera Miarinkofeno', NULL, '0101000020E6100000006F8104C587474069006F81044D33C0', NULL, NULL, 48, 63, 1),
('EEM Santa Jakoba Manalalondo', NULL, '0101000020E6100000C286A757CA8E47405FB532E1974233C0', NULL, NULL, 48, 64, 1),
('EEM Santa Laurent Ambatohatsipy', NULL, '0101000020E6100000BAA0BE654E7F47409E98F562283733C0', NULL, NULL, 48, 63, 1),
('EEM Santa Mikaely Andranonanahary', NULL, '0101000020E6100000253B3602F17E4740D34D6210585933C0', NULL, NULL, 49, 67, 1),
('EEM Santa Jaona Mpanao Batisa Imanga Manampisoa', NULL, NULL, NULL, NULL, 49, 67, 1),
('EEM Santa Jakoba Ambodiala', NULL, '0101000020E6100000774A07EBFF7C4740AA605452274833C0', NULL, NULL, 49, 67, 1),
('EEM Andraiketa', NULL, '0101000020E61000001FD7868A71764740C55565DF154933C0', NULL, NULL, 49, 67, 1),
('EEM Santa Petera Avaratrakolahy', NULL, '0101000020E61000001A34F44F708147402849D74CBE6933C0', NULL, NULL, 50, 65, 1),
('EEM Santa Jakoba Andranomangamanga', NULL, '0101000020E61000004C546F0D6C854740C02154A9D96B33C0', NULL, NULL, 50, 65, 1),
('EEM Santa Maria Virjina Analandambo', NULL, '0101000020E6100000A56B26DF6C8347400BB5A679C77133C0', NULL, NULL, 50, 65, 1),
('EEM ankenihenibe', NULL, '0101000020E6100000FDA02E52287F4740DDB1D826156933C0', NULL, NULL, 50, 65, 1),
('EEM Santa Rehetra Ramainandro', NULL, '0101000020E61000006B65C22FF57F47402F8672A25D4D33C0', NULL, 'https://web.facebook.com/EEM.Ramainandro', 51, 66, 1),
('EEM Santa Laurent Tsiafakamboa', NULL, '0101000020E61000004EEE77280A844740A67EDE54A45233C0', NULL, NULL, 51, 66, 1),
('EEM Santa Petera Manarivo', NULL, '0101000020E61000003C84F1D3B87F4740E63FA4DFBE4233C0', NULL, NULL, 51, 66, 1),
('EEM Santa Petera Mahasolo', NULL, '0101000020E61000000729780AB92E474032E719FB921D33C0', NULL, NULL, 53, 69, 1),
('EEM Santa Lioka Fenomanana', NULL, '0101000020E610000008CC43A67C2447409E42AED4B32433C0', NULL, NULL, 53, 69, 1),
('EEM Manohisoa Ampasika', NULL, '0101000020E61000000A4CA7751B144740AB933314774833C0', NULL, NULL, 53, 69, 1),
('EEM Analamiranga', NULL, '0101000020E6100000321EA5129E224740C0B33D7AC33D33C0', NULL, NULL, 53, 69, 1),
('EEM Anosiarivo', NULL, '0101000020E61000006803B00111264740BD35B055822133C0', NULL, NULL, 53, 69, 1),
('EEM Trinite Masina Amparihikambana anivosoa', NULL, '0101000020E61000001F115322892A4740D0EFFB372F2A33C0', NULL, NULL, 53, 69, 1),
('EEM Ampihoarandramena', NULL, '0101000020E61000009D6340F67A21474044317903CC0C33C0', NULL, NULL, 53, 69, 1),
('EEM Ankadinondry', NULL, '0101000020E61000007EE02A4F203C4740F99FFCDD3B0233C0', NULL, NULL, 53, 70, 1),
('EEM Abela Martiora Soavinandriana', NULL, '0101000020E610000001DBC1887D5E4740C24F1C40BF2B33C0', NULL, NULL, 54, 71, 1),
('EEM Ifanja Tsaramiakatra', NULL, '0101000020E610000024456458C5654740043C69E1B2DE32C0', NULL, NULL, 54, 71, 1),
('EEM Santa Andrea Antoby', NULL, '0101000020E6100000D6C4025FD15347403B53E8BCC63E33C0', NULL, NULL, 52, 72, 1),
('EEM Santa Jakoba Ambohibahoaka', NULL, '0101000020E6100000EF1B5F7B66454740A2276552434333C0', NULL, NULL, 52, 72, 1),
('EEM Santa Tomasy Amberomanga', NULL, '0101000020E61000004792205C014F474041D3122BA33D33C0', NULL, NULL, 52, 72, 1),
('EEM Amparaky', NULL, '0101000020E61000002D3F709527504740D61EF642014F33C0', NULL, NULL, 52, 72, 1),
('EEM Santa Paoly Tsiroanomandidy', NULL, '0101000020E610000086C954C1A80647409561DC0DA2C532C0', NULL, NULL, 55, 73, 1),
('EEM Antanambao', NULL, '0101000020E61000009F5A7D755518474048895DDBDBED32C0', NULL, NULL, 55, 74, 1),
('EEM Soafiadanana', NULL, '0101000020E6100000D482177D05FF46408F71C5C5515933C0', NULL, NULL, 55, 73, 1),
('EEM Antanisoa', NULL, '0101000020E6100000EFCA2E185C03474068942EFD4B8E32C0', NULL, NULL, 55, 73, 1),
('EEM Antsahatavolo', NULL, '0101000020E6100000BF60376C5B0447401ADF1797AADC32C0', NULL, NULL, 55, 73, 1),
('EEM Bemahatazana', NULL, '0101000020E61000004E44BFB67EFA46406281AFE8D60B33C0', NULL, NULL, 55, 73, 1),
('EEM kiranomena', NULL, '0101000020E6100000A60BB1FA230647408AADA069894D32C0', NULL, NULL, 55, 73, 1),
('Chapelle Militaire Anglican Ankadilalana', NULL, '0101000020E61000008DB7955E9BC34740EF6FD05E7DEC32C0', NULL, NULL, 55, 78, 1);

INSERT INTO public.horaire_culte (jour, libelle, debut, fin, eglise_id) VALUES
('Dimanche', 'Culte principal', '08:45:00', '11:00:00', 50),
('Dimanche', 'Culte principal', '06:30:00', '08:30:00', 138),
('Dimanche', 'Culte princpal', '09:30:00', '11:30:00', 138),
('Dimanche', 'Culte principal', '08:00:00', '10:00:00', 2),
('Dimanche', 'Culte principal', '09:15:00', '11:30:00', 42),
('Dimanche', '1er dimanche du mois', '08:00:00', '10:30:00', 42);

INSERT INTO public.import_job (statut, simulation, utilisateur_id, date_creation, date_debut, date_fin, lignes_lues, lignes_creees, nombre_erreurs, message) VALUES
('REUSSI', true, 1, '2026-12-15 21:07:56.805244', '2026-12-15 21:07:56.836262', '2026-12-15 21:07:56.936936', 439, 0, 0, 'Simulation sans erreur : rien n''a été écrit.'),
('REUSSI', false, 1, '2026-12-15 21:07:57.312598', '2026-12-15 21:07:57.316647', '2026-12-15 21:07:58.014792', 439, 438, 0, '438 ligne(s) créée(s).');

INSERT INTO public.import_fichier (job_id, nom_fichier, table_cible, ordre, lignes_lues, lignes_creees) VALUES
(1, 'ACA data v1 - role.csv', 'role', 1, 7, 0),
(1, 'ACA data v1 - type_ressource.csv', 'type_ressource', 2, 5, 0),
(1, 'ACA data v1 - clerge.csv', 'clerge', 3, 87, 0),
(1, 'ACA data v1 - diocèse.csv', 'diocese', 4, 1, 0),
(1, 'ACA data v1 - region.csv', 'region', 5, 3, 0),
(1, 'ACA data v1 - district.csv', 'district', 6, 13, 0),
(1, 'ACA data v1 - paroisse.csv', 'paroisse', 7, 55, 0),
(1, 'ACA data v1 - eglise.csv', 'eglise', 8, 221, 0),
(1, 'ACA data v1 - ressource.csv', 'ressource', 9, 38, 0),
(1, 'ACA data v1 - horaire_culte.csv', 'horaire_culte', 10, 6, 0),
(1, 'ACA data v1 - photos.csv', 'photo', 11, 3, 0),
(2, 'ACA data v1 - role.csv', 'role', 1, 7, 6),
(2, 'ACA data v1 - type_ressource.csv', 'type_ressource', 2, 5, 5),
(2, 'ACA data v1 - clerge.csv', 'clerge', 3, 87, 87),
(2, 'ACA data v1 - diocèse.csv', 'diocese', 4, 1, 1),
(2, 'ACA data v1 - region.csv', 'region', 5, 3, 3),
(2, 'ACA data v1 - district.csv', 'district', 6, 13, 13),
(2, 'ACA data v1 - paroisse.csv', 'paroisse', 7, 55, 55),
(2, 'ACA data v1 - eglise.csv', 'eglise', 8, 221, 221),
(2, 'ACA data v1 - ressource.csv', 'ressource', 9, 38, 38),
(2, 'ACA data v1 - horaire_culte.csv', 'horaire_culte', 10, 6, 6),
(2, 'ACA data v1 - photos.csv', 'photo', 11, 3, 3);

INSERT INTO public.photo (url, description, date_ajout, type_entite, entite_id) VALUES
('https://example.com/photos/eglise-centrale.jpg', 'Photo de l''Église Centrale', '2026-11-16', 'eglise', 1),
('https://example.com/photos/clerge-1.jpg', 'Photo du responsable', '2026-11-16', 'clerge', 2),
('https://example.com/photos/ecole.jpg', 'Photo de l''école paroissiale', '2026-11-16', 'ressource', 1);

INSERT INTO public.type_ressource (nom) VALUES
('École'),
('Centre de santé'),
('Toby'),
('Couvent'),
('akany');

INSERT INTO public.ressource (nom, adresse, localisation, type_id, eglise_id, responsable_id, etat) VALUES
('COLLEGE ANGLICAN AVARATRAKOLAHY', 'Avaratrakolahy', NULL, 1, 193, NULL, 1),
('COLLEGE ANGLICAN FARAVOHITRA', 'Faravohitra', NULL, 1, 81, NULL, 1),
('COLLEGE ANGLICAN JEAN MARCEL RAMAINANDRO', 'Ramainandro', NULL, 1, 197, NULL, 1),
('COLLEGE ANGLICAN REMI JOSEPH RABENIRINA', 'Anjazafohy', NULL, 1, 146, NULL, 1),
('COLLEGE ST JEAN BAPTISTE ANJANAMINOVOLA/LYCEE ST JEAN BAPTISTE ANJANAMINOVOLA', 'Anjanaminovola', NULL, 1, 107, NULL, 1),
('ECOLE PRIVEE ANGLICAN AMBATOLAHY LOVASOA', 'AMBATOLAHY LOVASOA', NULL, 1, 168, NULL, 1),
('ECOLE PRIVEE ANGLICAN AMBATOMALAZA', 'Ambatomalaza-Talatanivolonondry', NULL, 1, 6, NULL, 1),
('ECOLE PRIVEE ANGLICAN AMBOHITRAIVO', 'Ambohitraivo', NULL, 1, 185, NULL, 1),
('ECOLE PRIVEE ANGLICAN AMBOLONTSANGANA', 'Ambolontsangana', NULL, 1, 164, NULL, 1),
('ECOLE PRIVEE ANGLICAN AMBONDRONA', 'Ambondrona', NULL, 1, 126, NULL, 1),
('ECOLE PRIVEE ANGLICAN IMANGA MANAMPISOA', 'Imanga Manampisoa', NULL, 1, 190, NULL, 1),
('ECOLE PRIVEE ANGLICAN MIARINARIVOKELY', 'Miarinarivokely (Miandrarivo)', NULL, 1, 175, NULL, 1),
('ECOLE PRIVEE ANGLICAN MIARINKOFENO', 'Miarinkofeno', NULL, 1, 186, NULL, 1),
('ECOLE PRIVEE ANGLICAN TSARAFARITRA', 'Tsarafaritra (Faratsiho)', NULL, 1, 127, NULL, 1),
('ECOLE PRIVEE ANGLICAN TSARAMIAKATRA', 'Tsaramiakatra (Soavinandrina)', NULL, 1, 209, NULL, 1),
('ECOLE PRIVEE ANGLICAN ANKADIEFAJORO', 'ankadiefajoro', NULL, 1, NULL, NULL, 1),
('KASMAR BEMASOANDRO', 'Bemasoandro Mahitsy', NULL, NULL, 157, NULL, 1),
('LYCEE ALBERT RAKOTO RATSIMAMANGA', 'Antrafonomby', NULL, 1, 110, NULL, 1),
('LYCEE LA DESTINEE SOAVINANDRIANA', 'Soavinandriana', NULL, 1, 208, NULL, 1),
('LYCEE PRIVEE MAC MAHON FARATSIHO', 'Faratsiho', NULL, 1, 125, NULL, 1),
('Lycée Seth Ephraim Randrianovona Antanetibe Zazamanga', 'Antanetibe Zazamanga', NULL, 1, 22, NULL, 1),
('LYSLA-LYCEE SAINT LAURENT AMBOHIMANORO', 'AMBOHIMANORO', NULL, 1, 138, 77, 1),
('SATMA-SEKOLY ANGLIKANA TRINITE MASINA AVARATRANJOMA', 'AVARATRANJOMA', NULL, 1, 137, NULL, 1),
('ST JEAN AMBOHIMANGAKELY', 'AMBOHIMANGAKELY', NULL, 1, 3, NULL, 1),
('TOBY KANA', 'ANOSIBE AN’ALA', NULL, 3, 76, NULL, 1),
('EVECHE AMBOHIMANORO', 'AMBOHIMANORO', NULL, NULL, NULL, NULL, 1),
('IFLA IAVOAMBONY', 'IAVOAMBONY', NULL, NULL, NULL, 14, 1),
('IAFTDC/FOFIA AMBATONDRAKOTO', 'AMBATONDRAKOTO', NULL, NULL, NULL, 5, 1),
('AKANY TAFITA SAHASOA', 'ANOSIBE', NULL, 5, NULL, NULL, 1),
('AKANY FAMONJENA', 'AMBOHIDRATRIMO', NULL, 5, NULL, NULL, 1),
('DISPENSAIRE TSINJOHASINA', 'AMBOHIDRATRIMO', NULL, 2, 156, NULL, 1),
('COUVENT HASINA', 'AMBOHIDRATRIMO', NULL, 4, 156, NULL, 1),
('KOLEJY TEOLOJIKA SANTA PAOLY AMBATOHARANANA', 'AMBATOHARANANA', NULL, NULL, 13, 10, 1),
('MOZEA SANTA PAOLY AMBATOHARANANA', 'AMBATOHARANANA', NULL, NULL, 13, 10, 1),
('TOBY MADERA AMBONDRONA', 'FARATSIHO', NULL, 3, 126, NULL, 1),
('TOBY SOAVINANDRIANA SY AKANY NY AKANIKO', NULL, NULL, 3, 208, NULL, 1),
('KIANGARA', NULL, NULL, NULL, NULL, NULL, 1),
('TOBY AVARATRAKOLAHY', NULL, NULL, 3, 193, NULL, 1);
