-- =========================================================
-- ANNULATION du script V5__sprint4_niveaux.sql
--
-- Retour à l'échelle V4 : niveau 5 = Évêque ... 1 = Katekista, 0 = Diacre (ancien = 6 - nouveau).
--
-- ATTENTION : un rôle de niveau supérieur à 6 (ajouté après V5, par exemple par l'import) n'a pas
-- d'équivalent dans l'ancienne échelle (0 à 5). Le script échoue tant qu'un tel rôle existe :
-- le retirer (ou le renuméroter) avant d'annuler.
-- =========================================================

DO $$
BEGIN
    IF EXISTS (SELECT 1 FROM role WHERE niveau > 6) THEN
        RAISE EXCEPTION 'Rôle de niveau supérieur à 6 présent : aucun équivalent dans l''échelle V4';
    END IF;
END $$;

ALTER TABLE role DROP CONSTRAINT IF EXISTS ck_role_niveau;

DO $$
BEGIN
    IF EXISTS (SELECT 1 FROM role WHERE nom = 'Évêque' AND niveau = 1) THEN
        UPDATE role SET niveau = niveau + 100 WHERE niveau BETWEEN 1 AND 6;
        UPDATE role SET niveau = 106 - niveau WHERE niveau BETWEEN 101 AND 106;
    END IF;
END $$;

ALTER TABLE role ADD CONSTRAINT ck_role_niveau CHECK (niveau BETWEEN 0 AND 5);
