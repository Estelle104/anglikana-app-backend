package com.anglikana.backoffice.entity;

/**
 * État d'un import (colonne {@code import_job.statut}), énumération fermée : pending, running,
 * succeeded et failed de la règle REST R-ASY-02.
 */
public enum StatutImport {

    /** Créé, en attente d'un thread. */
    EN_ATTENTE,
    /** En cours de contrôle ou d'écriture. */
    EN_COURS,
    /** Terminé sans erreur : données écrites, ou simulation valide (rien d'écrit). */
    REUSSI,
    /** Terminé avec au moins une erreur, ou interrompu : rien n'a été écrit. */
    ECHOUE;

    /** Vrai tant que l'import n'est pas terminé. */
    public boolean estActif() {
        return this == EN_ATTENTE || this == EN_COURS;
    }
}
