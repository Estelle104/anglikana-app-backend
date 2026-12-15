package com.anglikana.backoffice.dto;

/** Un fichier reçu par un import et la table détectée par son en-tête. */
public class ImportFichierDTO {

    private String nomFichier;
    /** Table détectée ; null si l'en-tête n'est reconnu par aucune table ou si le fichier est illisible. */
    private String table;
    /** Ordre de traitement de la table (1 = role ... 11 = photo) ; null sans table. */
    private Integer ordre;
    private int lignesLues;
    private int lignesCreees;

    public String getNomFichier() { return nomFichier; }
    public void setNomFichier(String nomFichier) { this.nomFichier = nomFichier; }

    public String getTable() { return table; }
    public void setTable(String table) { this.table = table; }

    public Integer getOrdre() { return ordre; }
    public void setOrdre(Integer ordre) { this.ordre = ordre; }

    public int getLignesLues() { return lignesLues; }
    public void setLignesLues(int lignesLues) { this.lignesLues = lignesLues; }

    public int getLignesCreees() { return lignesCreees; }
    public void setLignesCreees(int lignesCreees) { this.lignesCreees = lignesCreees; }
}
