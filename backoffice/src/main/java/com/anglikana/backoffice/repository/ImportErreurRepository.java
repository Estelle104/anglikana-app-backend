package com.anglikana.backoffice.repository;

import com.anglikana.backoffice.entity.ImportErreur;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface ImportErreurRepository extends JpaRepository<ImportErreur, Integer> {

    /** Erreurs d'un import dans l'ordre d'enregistrement : fichier, puis première ligne concernée. */
    Page<ImportErreur> findByJobIdOrderByIdAsc(Integer jobId, Pageable pageable);
}
