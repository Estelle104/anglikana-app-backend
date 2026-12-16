package com.anglikana.backoffice.repository;

import com.anglikana.backoffice.entity.ImportFichier;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;

@Repository
public interface ImportFichierRepository extends JpaRepository<ImportFichier, Integer> {

    /** Fichiers de plusieurs imports en une requête (page de l'historique), dans l'ordre d'enregistrement. */
    List<ImportFichier> findByJobIdInOrderByIdAsc(Collection<Integer> jobIds);
}
