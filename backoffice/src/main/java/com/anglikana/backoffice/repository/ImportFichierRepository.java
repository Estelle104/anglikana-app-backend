package com.anglikana.backoffice.repository;

import com.anglikana.backoffice.entity.ImportFichier;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface ImportFichierRepository extends JpaRepository<ImportFichier, Integer> {
}
