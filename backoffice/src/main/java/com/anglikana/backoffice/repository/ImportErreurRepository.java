package com.anglikana.backoffice.repository;

import com.anglikana.backoffice.entity.ImportErreur;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface ImportErreurRepository extends JpaRepository<ImportErreur, Integer> {
}
