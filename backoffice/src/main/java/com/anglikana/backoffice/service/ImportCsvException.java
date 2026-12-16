package com.anglikana.backoffice.service;

/**
 * Refus d'une demande d'import avant la création du job : aucun fichier envoyé (400), ou un import
 * déjà en attente ou en cours (409). Toute autre erreur (fichier, valeur, référence) est historisée
 * dans le job. Le message, en français, ne contient jamais de valeur des fichiers.
 */
public class ImportCsvException extends RuntimeException {

    public static final int REQUETE_INVALIDE = 400;
    public static final int CONFLIT = 409;

    private final int statut;

    public ImportCsvException(int statut, String message) {
        super(message);
        this.statut = statut;
    }

    /** Code HTTP à renvoyer : 400 ou 409. */
    public int getStatut() { return statut; }
}
