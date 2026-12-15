-- =========================================================
-- SPRINT 4 : rattachement facultatif d'une ressource
--
-- Les données réelles comptent des ressources qui ne dépendent d'aucune église (évêché, instituts,
-- akany…) ou dont le type n'existe pas encore. Pour l'instant, ressource.eglise_id et
-- ressource.type_id deviennent facultatifs (NULL autorisé). Les clés étrangères sont conservées.
--
-- Une ressource sans église n'entre ni dans le périmètre d'un responsable d'église, ni dans le
-- tableau de bord ; l'API REST des ressources exige toujours une église à la création.
--
-- Script idempotent (DROP NOT NULL sur une colonne déjà facultative ne fait rien).
-- Annulation : V6__sprint4_ressource_rattachement_facultatif_rollback.sql
-- =========================================================

ALTER TABLE ressource ALTER COLUMN eglise_id DROP NOT NULL;
ALTER TABLE ressource ALTER COLUMN type_id DROP NOT NULL;
