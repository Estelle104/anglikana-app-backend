package com.anglikana.backoffice.repository;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.springframework.stereotype.Repository;

/**
 * Verrou applicatif PostgreSQL des imports CSV. Les tables importées n'ont pas de contrainte
 * d'unicité : deux imports simultanés pourraient chacun ne pas voir les lignes de l'autre et créer
 * des doublons. Le verrou les sérialise : le second attend la fin de la transaction du premier,
 * puis voit ses lignes lors de son propre contrôle des doublons.
 */
@Repository
public class VerrouImportRepository {

    /**
     * Clé du verrou des imports qui écrivent des données (import généralisé et import du clergé
     * seul) : les deux écrivent dans {@code clerge}, une seule clé les sérialise entre eux.
     */
    public static final long CLE_IMPORT_DONNEES = 4_001L;

    /** Clé du verrou de l'import du clergé : celle de tous les imports de données. */
    public static final long CLE_IMPORT_CLERGE = CLE_IMPORT_DONNEES;

    /*
     * pg_advisory_xact_lock renvoie le type SQL void, que Hibernate ne sait pas lire : le count(*)
     * donne un résultat ordinaire. Le verrou est relâché à la fin de la transaction.
     */
    private static final String SQL_VERROU = """
            SELECT count(*) FROM (SELECT pg_advisory_xact_lock(:cle)) verrou
            """;

    @PersistenceContext
    private EntityManager entityManager;

    /** Prend le verrou de l'import, ou attend qu'il soit libre. Exige une transaction ouverte. */
    public void verrouiller(long cle) {
        entityManager.createNativeQuery(SQL_VERROU)
                .setParameter("cle", cle)
                .getSingleResult();
    }
}
