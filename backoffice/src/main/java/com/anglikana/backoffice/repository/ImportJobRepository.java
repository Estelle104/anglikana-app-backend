package com.anglikana.backoffice.repository;

import com.anglikana.backoffice.entity.ImportJob;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface ImportJobRepository extends JpaRepository<ImportJob, Integer> {
}
