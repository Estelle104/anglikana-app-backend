-- =========================================================
-- SPRINT 4 : rôles alignés sur le fichier d'import du clergé
--
-- Le fichier d'import du clergé (colonne role_id) numérote les rôles du plus haut au plus bas :
--   1 Évêque (niveau 5), 2 Archidiacre (4), 3 Doyen (3), 4 Presbytère (2), 5 Katekista (1),
--   6 Diacre (0).
-- Jusqu'ici la table role suivait id = niveau (1 Katekista ... 5 Évêque) et n'avait pas de Diacre.
--
-- 1. ck_role_niveau accepte le niveau 0 (Diacre : aucun droit d'administration).
-- 2. Renumérotation id -> 6 - id de la table role et de clerge.role_id. Chaque clergé garde le
--    même niveau, donc les mêmes droits.
-- 3. Ajout du rôle Diacre (id 6, niveau 0).
--
-- Script idempotent : la renumérotation n'a lieu que si l'id 1 est encore « Katekista » ; le
-- Diacre n'est ajouté que s'il n'existe ni id 6 ni niveau 0.
-- Annulation : V4__sprint4_roles_rollback.sql
-- =========================================================

-- ---------------------------------------------------------
-- Niveau 0 autorisé
-- ---------------------------------------------------------
ALTER TABLE role DROP CONSTRAINT IF EXISTS ck_role_niveau;
ALTER TABLE role ADD CONSTRAINT ck_role_niveau CHECK (niveau BETWEEN 0 AND 5);

-- ---------------------------------------------------------
-- Renumérotation : id = 6 - niveau
-- ---------------------------------------------------------
DO $$
BEGIN
    IF EXISTS (SELECT 1 FROM role WHERE id = 1 AND nom = 'Katekista') THEN
        -- La clé étrangère est retirée le temps de renuméroter les deux tables.
        ALTER TABLE clerge DROP CONSTRAINT IF EXISTS fk_clerge_role;

        -- Deux étapes : PostgreSQL vérifie la clé primaire ligne à ligne, un échange direct
        -- (1 <-> 5) échouerait.
        UPDATE role SET id = id + 100 WHERE id BETWEEN 1 AND 5;
        UPDATE role SET id = 106 - id WHERE id BETWEEN 101 AND 105;

        UPDATE clerge SET role_id = 6 - role_id WHERE role_id BETWEEN 1 AND 5;

        ALTER TABLE clerge ADD CONSTRAINT fk_clerge_role
            FOREIGN KEY (role_id) REFERENCES role(id);
    END IF;
END $$;

-- ---------------------------------------------------------
-- Rôle Diacre
-- ---------------------------------------------------------
INSERT INTO role (id, nom, niveau, description)
SELECT 6, 'Diacre', 0, 'Diacre, sans droit d''administration'
WHERE NOT EXISTS (SELECT 1 FROM role WHERE id = 6 OR niveau = 0);

SELECT setval('role_id_seq', (SELECT MAX(id) FROM role));
