package com.anglikana.backoffice.service;

import com.anglikana.backoffice.service.LigneValidee.Cible;

import jakarta.persistence.EntityManager;

/**
 * Écriture d'un import : enregistre les entités et leur donne leurs parents à partir des cibles
 * résolues. Une cible du lot désigne une entité déjà enregistrée (sa table est écrite avant) ; une
 * cible en base devient une référence JPA, sans lecture.
 */
public class LiaisonImport {

    private final EntityManager entityManager;

    public LiaisonImport(EntityManager entityManager) {
        this.entityManager = entityManager;
    }

    /**
     * Entité désignée par la référence d'une colonne ; null si la colonne est vide.
     *
     * @throws IllegalStateException si la cible n'est pas vérifiable (jamais le cas d'un lot sans erreur)
     */
    public <T> T entite(LigneValidee<?> ligne, String colonne, Class<T> type) {
        Cible cible = ligne.cible(colonne);
        if (cible == null) {
            return null;
        }
        if (cible.ligne() != null) {
            return type.cast(cible.ligne().getEntite());
        }
        if (cible.idBase() != null) {
            return entityManager.getReference(type, cible.idBase());
        }
        throw new IllegalStateException("Référence non vérifiable : écriture impossible");
    }

    /** Id en base de la ligne désignée par la référence d'une colonne (photo) ; null si vide. */
    public Integer id(LigneValidee<?> ligne, String colonne) {
        Cible cible = ligne.cible(colonne);
        if (cible == null) {
            return null;
        }
        if (cible.ligne() != null) {
            return (Integer) entityManager.getEntityManagerFactory().getPersistenceUnitUtil()
                    .getIdentifier(cible.ligne().getEntite());
        }
        if (cible.idBase() != null) {
            return cible.idBase();
        }
        throw new IllegalStateException("Référence non vérifiable : écriture impossible");
    }

    /** Enregistre l'entité ; son id (IDENTITY) est attribué tout de suite par la base. */
    void enregistrer(Object entite) {
        entityManager.persist(entite);
    }
}
