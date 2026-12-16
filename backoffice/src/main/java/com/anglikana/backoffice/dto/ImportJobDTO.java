package com.anglikana.backoffice.dto;

import com.anglikana.backoffice.entity.StatutImport;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Un import (job) : statut, auteur, dates, compteurs et fichiers reçus. Statuts : EN_ATTENTE,
 * EN_COURS, REUSSI, ECHOUE (pending, running, succeeded, failed). Les erreurs se consultent à part,
 * page par page.
 */
public class ImportJobDTO {

    private Integer id;
    private StatutImport statut;
    /** Vrai : contrôles seuls, rien n'est écrit. */
    private boolean simulation;
    /** Nom d'utilisateur de l'auteur. */
    private String auteur;
    private LocalDateTime dateCreation;
    private LocalDateTime dateDebut;
    private LocalDateTime dateFin;
    private int lignesLues;
    private int lignesCreees;
    /** Une erreur par ligne et par règle non respectée, une par erreur de fichier. */
    private int nombreErreurs;
    /** Bilan ou cause d'un échec, sans valeur des fichiers. */
    private String message;
    private List<ImportFichierDTO> fichiers;

    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }

    public StatutImport getStatut() { return statut; }
    public void setStatut(StatutImport statut) { this.statut = statut; }

    public boolean isSimulation() { return simulation; }
    public void setSimulation(boolean simulation) { this.simulation = simulation; }

    public String getAuteur() { return auteur; }
    public void setAuteur(String auteur) { this.auteur = auteur; }

    public LocalDateTime getDateCreation() { return dateCreation; }
    public void setDateCreation(LocalDateTime dateCreation) { this.dateCreation = dateCreation; }

    public LocalDateTime getDateDebut() { return dateDebut; }
    public void setDateDebut(LocalDateTime dateDebut) { this.dateDebut = dateDebut; }

    public LocalDateTime getDateFin() { return dateFin; }
    public void setDateFin(LocalDateTime dateFin) { this.dateFin = dateFin; }

    public int getLignesLues() { return lignesLues; }
    public void setLignesLues(int lignesLues) { this.lignesLues = lignesLues; }

    public int getLignesCreees() { return lignesCreees; }
    public void setLignesCreees(int lignesCreees) { this.lignesCreees = lignesCreees; }

    public int getNombreErreurs() { return nombreErreurs; }
    public void setNombreErreurs(int nombreErreurs) { this.nombreErreurs = nombreErreurs; }

    public String getMessage() { return message; }
    public void setMessage(String message) { this.message = message; }

    public List<ImportFichierDTO> getFichiers() { return fichiers; }
    public void setFichiers(List<ImportFichierDTO> fichiers) { this.fichiers = fichiers; }
}
