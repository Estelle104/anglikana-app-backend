package com.anglikana.backoffice.dto;

import java.util.ArrayList;
import java.util.List;

/**
 * Résultat d'un import CSV. L'import est tout ou rien : dès que nombreErreurs est supérieur à 0,
 * aucune ligne n'est écrite (lignesCreees = 0).
 */
public class ImportRapportDTO {

    /** Lignes de données lues (en-tête exclu). */
    private int lignesLues;
    /** Lignes écrites en base ; 0 en simulation ou en cas d'erreur. */
    private int lignesCreees;
    /** Vrai si le fichier a seulement été validé, sans écriture. */
    private boolean simulation;
    /** Nombre total de lignes en erreur, chaque règle comptée séparément. */
    private int nombreErreurs;
    /** Erreurs regroupées par colonne et par règle ; liste plafonnée (nombreErreurs reste exact). */
    private List<ImportErreurDTO> erreurs = new ArrayList<>();

    public int getLignesLues() { return lignesLues; }
    public void setLignesLues(int lignesLues) { this.lignesLues = lignesLues; }

    public int getLignesCreees() { return lignesCreees; }
    public void setLignesCreees(int lignesCreees) { this.lignesCreees = lignesCreees; }

    public boolean isSimulation() { return simulation; }
    public void setSimulation(boolean simulation) { this.simulation = simulation; }

    public int getNombreErreurs() { return nombreErreurs; }
    public void setNombreErreurs(int nombreErreurs) { this.nombreErreurs = nombreErreurs; }

    public List<ImportErreurDTO> getErreurs() { return erreurs; }
    public void setErreurs(List<ImportErreurDTO> erreurs) { this.erreurs = erreurs; }
}
