package com.anglikana.backoffice.repository;

import com.anglikana.backoffice.entity.ImportJob;
import com.anglikana.backoffice.entity.StatutImport;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.Optional;

@Repository
public interface ImportJobRepository extends JpaRepository<ImportJob, Integer> {

    boolean existsByStatutIn(Collection<StatutImport> statuts);

    /** Historique, du plus récent au plus ancien (id en dernier critère : ordre total), avec l'auteur. */
    @EntityGraph(attributePaths = "utilisateur")
    Page<ImportJob> findAllByOrderByDateCreationDescIdDesc(Pageable pageable);

    @EntityGraph(attributePaths = "utilisateur")
    Page<ImportJob> findByStatutOrderByDateCreationDescIdDesc(StatutImport statut, Pageable pageable);

    @EntityGraph(attributePaths = "utilisateur")
    Optional<ImportJob> findAvecUtilisateurById(Integer id);

    /** Passe en échec les imports restés actifs (serveur arrêté pendant leur exécution). */
    @Modifying
    @Query("update ImportJob j set j.statut = :echec, j.message = :message, j.dateFin = :maintenant "
            + "where j.statut in :actifs")
    int interrompre(@Param("actifs") Collection<StatutImport> actifs,
                    @Param("echec") StatutImport echec,
                    @Param("message") String message,
                    @Param("maintenant") LocalDateTime maintenant);
}
