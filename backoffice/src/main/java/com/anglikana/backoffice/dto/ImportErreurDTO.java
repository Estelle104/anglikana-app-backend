package com.anglikana.backoffice.dto;

/**
 * Une règle non respectée par une ou plusieurs lignes d'un fichier importé. La valeur fautive n'est
 * jamais reprise (données personnelles) : seules la colonne, la règle et les lignes sont données.
 */
public class ImportErreurDTO {

    /** Colonne concernée, ou null pour une erreur qui porte sur toute la ligne. */
    private String colonne;
    private String regle;
    /** Numéros de ligne du fichier (en-tête = ligne 1), en plages : "2-4,9". */
    private String lignes;
    private int occurrences;

    public ImportErreurDTO() {
    }

    public ImportErreurDTO(String colonne, String regle, String lignes, int occurrences) {
        this.colonne = colonne;
        this.regle = regle;
        this.lignes = lignes;
        this.occurrences = occurrences;
    }

    public String getColonne() { return colonne; }
    public void setColonne(String colonne) { this.colonne = colonne; }

    public String getRegle() { return regle; }
    public void setRegle(String regle) { this.regle = regle; }

    public String getLignes() { return lignes; }
    public void setLignes(String lignes) { this.lignes = lignes; }

    public int getOccurrences() { return occurrences; }
    public void setOccurrences(int occurrences) { this.occurrences = occurrences; }
}
