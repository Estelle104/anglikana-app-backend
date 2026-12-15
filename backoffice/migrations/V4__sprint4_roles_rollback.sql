-- =========================================================
-- ANNULATION du script V4__sprint4_roles.sql
--
-- ATTENTION :
--   - les clergés de rôle Diacre (id 6) perdent leur rôle (role_id = NULL). Leur niveau reste 0 :
--     ils n'avaient déjà aucun droit d'administration ;
--   - la table role revient à id = niveau (1 Katekista ... 5 Évêque). Chaque clergé garde le même
--     niveau ;
--   - ck_role_niveau revient à 1..5.
-- =========================================================

-- ---------------------------------------------------------
-- Retrait du rôle Diacre
-- ---------------------------------------------------------
UPDATE clerge SET role_id = NULL WHERE role_id = 6;
DELETE FROM role WHERE id = 6 AND nom = 'Diacre';

-- ---------------------------------------------------------
-- Renumérotation inverse : id = niveau
-- ---------------------------------------------------------
DO $$
BEGIN
    IF EXISTS (SELECT 1 FROM role WHERE id = 1 AND nom = 'Évêque') THEN
        ALTER TABLE clerge DROP CONSTRAINT IF EXISTS fk_clerge_role;

        UPDATE role SET id = id + 100 WHERE id BETWEEN 1 AND 5;
        UPDATE role SET id = 106 - id WHERE id BETWEEN 101 AND 105;

        UPDATE clerge SET role_id = 6 - role_id WHERE role_id BETWEEN 1 AND 5;

        ALTER TABLE clerge ADD CONSTRAINT fk_clerge_role
            FOREIGN KEY (role_id) REFERENCES role(id);
    END IF;
END $$;

SELECT setval('role_id_seq', (SELECT MAX(id) FROM role));

-- ---------------------------------------------------------
-- Niveau 0 de nouveau interdit
-- ---------------------------------------------------------
ALTER TABLE role DROP CONSTRAINT IF EXISTS ck_role_niveau;
ALTER TABLE role ADD CONSTRAINT ck_role_niveau CHECK (niveau BETWEEN 1 AND 5);
