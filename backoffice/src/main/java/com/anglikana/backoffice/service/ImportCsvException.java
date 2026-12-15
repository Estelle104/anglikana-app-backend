package com.anglikana.backoffice.service;

/**
 * Refus d'un fichier importé dans son ensemble, avant tout contrôle des lignes : fichier absent ou
 * vide, extension, encodage, en-tête non conforme (400), ou taille au-dessus du plafond (413).
 * Le message, en français, ne contient jamais de valeur du fichier.
 */
public class ImportCsvException extends RuntimeException {

    public static final int REQUETE_INVALIDE = 400;
    public static final int FICHIER_TROP_GROS = 413;

    private final int statut;

    public ImportCsvException(int statut, String message) {
        super(message);
        this.statut = statut;
    }

    /** Code HTTP à renvoyer : 400 ou 413. */
    public int getStatut() { return statut; }
}
