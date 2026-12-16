package com.anglikana.backoffice.dto;

/**
 * Une erreur d'un import (ligne de {@code import_erreur}) : une règle non respectée par une ou
 * plusieurs lignes d'un fichier, ou par le fichier entier. La valeur fautive n'est jamais reprise.
 */
public class ImportErreurDTO {

    private String nomFichier;
    /** Table détectée pour le fichier ; null si son en-tête n'a pas été reconnu. */
    private String table;
    /** Colonne concernée ; null pour une erreur sur toute la ligne ou tout le fichier. */
    private String colonne;
    private String description;
    /** Lignes du fichier en plages (en-tête = ligne 1) : "2-4,9" ; null pour tout le fichier. */
    private String lignes;
    private int occurrences;

    public String getNomFichier() { return nomFichier; }
    public void setNomFichier(String nomFichier) { this.nomFichier = nomFichier; }

    public String getTable() { return table; }
    public void setTable(String table) { this.table = table; }

    public String getColonne() { return colonne; }
    public void setColonne(String colonne) { this.colonne = colonne; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public String getLignes() { return lignes; }
    public void setLignes(String lignes) { this.lignes = lignes; }

    public int getOccurrences() { return occurrences; }
    public void setOccurrences(int occurrences) { this.occurrences = occurrences; }
}
