package com.anglikana.backoffice.mapper;

import com.anglikana.backoffice.dto.ImportErreurDTO;
import com.anglikana.backoffice.dto.ImportFichierDTO;
import com.anglikana.backoffice.dto.ImportJobDTO;
import com.anglikana.backoffice.entity.ImportErreur;
import com.anglikana.backoffice.entity.ImportFichier;
import com.anglikana.backoffice.entity.ImportJob;

import java.util.List;

/** Conversion de l'historique des imports en DTO. */
public final class ImportMapper {

    private ImportMapper() {
    }

    /** L'auteur doit être chargé (graphe d'entité) ou l'appel fait dans une transaction. */
    public static ImportJobDTO toDTO(ImportJob job, List<ImportFichier> fichiers) {
        ImportJobDTO dto = new ImportJobDTO();
        dto.setId(job.getId());
        dto.setStatut(job.getStatut());
        dto.setSimulation(Boolean.TRUE.equals(job.getSimulation()));
        dto.setAuteur(job.getUtilisateur() != null ? job.getUtilisateur().getNomUtilisateur() : null);
        dto.setDateCreation(job.getDateCreation());
        dto.setDateDebut(job.getDateDebut());
        dto.setDateFin(job.getDateFin());
        dto.setLignesLues(job.getLignesLues());
        dto.setLignesCreees(job.getLignesCreees());
        dto.setNombreErreurs(job.getNombreErreurs());
        dto.setMessage(job.getMessage());
        dto.setFichiers(fichiers.stream().map(ImportMapper::toDTO).toList());
        return dto;
    }

    public static ImportFichierDTO toDTO(ImportFichier fichier) {
        ImportFichierDTO dto = new ImportFichierDTO();
        dto.setNomFichier(fichier.getNomFichier());
        dto.setTable(fichier.getTableCible());
        dto.setOrdre(fichier.getOrdre());
        dto.setLignesLues(fichier.getLignesLues());
        dto.setLignesCreees(fichier.getLignesCreees());
        return dto;
    }

    public static ImportErreurDTO toDTO(ImportErreur erreur) {
        ImportErreurDTO dto = new ImportErreurDTO();
        dto.setNomFichier(erreur.getNomFichier());
        dto.setTable(erreur.getTableCible());
        dto.setColonne(erreur.getColonne());
        dto.setDescription(erreur.getDescription());
        dto.setLignes(erreur.getLignes());
        dto.setOccurrences(erreur.getOccurrences());
        return dto;
    }
}
