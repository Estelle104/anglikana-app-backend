-- =========================================================
-- ANNULATION du script V6__sprint4_ressource_rattachement_facultatif.sql
--
-- ATTENTION : le script échoue tant qu'une ressource n'a pas d'église ou pas de type. Rattacher
-- ces ressources (ou les supprimer) avant d'annuler.
-- =========================================================

DO $$
BEGIN
    IF EXISTS (SELECT 1 FROM ressource WHERE eglise_id IS NULL OR type_id IS NULL) THEN
        RAISE EXCEPTION 'Ressource sans église ou sans type présente : la rattacher avant d''annuler V6';
    END IF;
END $$;

ALTER TABLE ressource ALTER COLUMN eglise_id SET NOT NULL;
ALTER TABLE ressource ALTER COLUMN type_id SET NOT NULL;
