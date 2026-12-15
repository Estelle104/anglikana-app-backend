-- =========================================================
-- SPRINT 4 : inversion de l'échelle des niveaux
--
-- Jusqu'ici : niveau 5 = le plus haut (Évêque) ... 1 = Katekista, 0 = Diacre.
-- Désormais : niveau 1 = le plus haut (Évêque, administrateur) ; plus le niveau est grand, plus
-- l'accès est restreint : 1 Évêque, 2 Archidiacre, 3 Doyen, 4 Presbytère, 5 Katekista, 6 Diacre.
-- Le niveau est donc égal à l'id du rôle (numérotation de la migration V4). D'autres rôles peuvent
-- s'ajouter au-delà (7, 8...) : ck_role_niveau n'impose plus que niveau >= 1.
--
-- Un compte dont le clergé n'a pas de rôle n'a aucun accès (géré par l'application).
--
-- Correspondance : nouveau niveau = 6 - ancien niveau, pour les niveaux 0 à 5. Chaque clergé garde
-- les mêmes droits.
--
-- Script idempotent : l'inversion n'a lieu que si l'Évêque a encore le niveau 5.
-- Annulation : V5__sprint4_niveaux_rollback.sql
-- =========================================================

ALTER TABLE role DROP CONSTRAINT IF EXISTS ck_role_niveau;

DO $$
BEGIN
    IF EXISTS (SELECT 1 FROM role WHERE nom = 'Évêque' AND niveau = 5) THEN
        -- Deux étapes : uk_role_niveau est vérifiée ligne à ligne, un échange direct (0 <-> 6,
        -- 1 <-> 5...) échouerait.
        UPDATE role SET niveau = niveau + 100 WHERE niveau BETWEEN 0 AND 5;
        UPDATE role SET niveau = 106 - niveau WHERE niveau BETWEEN 100 AND 105;
    END IF;
END $$;

ALTER TABLE role ADD CONSTRAINT ck_role_niveau CHECK (niveau >= 1);
