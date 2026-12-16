package com.anglikana.backoffice.repository;

import com.anglikana.backoffice.service.TableImport;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.springframework.stereotype.Repository;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Identifiants des lignes actives d'une table, pour vérifier qu'une référence d'un fichier d'import
 * (fichier de la table visée absent du lot) désigne bien une ligne existante.
 *
 * <p>SQL natif : le nom de la table vient uniquement de la liste blanche ci-dessous, indexée par
 * {@link TableImport}. Les tables à suppression logique sont filtrées sur {@code etat = 1}.</p>
 */
@Repository
public class ReferencesImportRepository {

    @PersistenceContext
    private EntityManager entityManager;

    /** Identifiants des lignes actives de la table (toutes ses lignes si elle n'a pas de colonne etat). */
    public Set<Integer> idsActifs(TableImport table) {
        String sql = switch (table) {
            case ROLE -> "SELECT id FROM role";
            case TYPE_RESSOURCE -> "SELECT id FROM type_ressource";
            case CLERGE -> "SELECT id FROM clerge WHERE etat = 1";
            case DIOCESE -> "SELECT id FROM diocese WHERE etat = 1";
            case REGION -> "SELECT id FROM region WHERE etat = 1";
            case DISTRICT -> "SELECT id FROM district WHERE etat = 1";
            case PAROISSE -> "SELECT id FROM paroisse WHERE etat = 1";
            case EGLISE -> "SELECT id FROM eglise WHERE etat = 1";
            case RESSOURCE -> "SELECT id FROM ressource WHERE etat = 1";
            case HORAIRE_CULTE -> "SELECT id FROM horaire_culte";
            case PHOTO -> "SELECT id FROM photo";
        };
        @SuppressWarnings("unchecked")
        List<Number> ids = entityManager.createNativeQuery(sql).getResultList();
        Set<Integer> resultat = new HashSet<>();
        ids.forEach(id -> resultat.add(id.intValue()));
        return resultat;
    }
}
