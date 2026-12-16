package com.anglikana.backoffice.sprint4;

import com.anglikana.backoffice.entity.ImportErreur;
import com.anglikana.backoffice.entity.ImportFichier;
import com.anglikana.backoffice.entity.ImportJob;
import com.anglikana.backoffice.entity.StatutImport;
import com.anglikana.backoffice.entity.Utilisateur;
import com.anglikana.backoffice.service.CollecteurErreursImport;
import com.anglikana.backoffice.service.TableImport;

import jakarta.persistence.PersistenceException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import org.springframework.test.context.TestPropertySource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Tables techniques de l'historique des imports (database/003-technique.sql) sur la base
 * PostgreSQL configurée : correspondance des entités, un seul import actif, une seule ligne par
 * erreur identique, suppression en cascade. Chaque test est annulé à la fin.
 */
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@TestPropertySource(properties = "spring.jpa.hibernate.ddl-auto=none")
class ImportHistoriquePostgisIntegrationTest {

    @Autowired private TestEntityManager em;

    private Utilisateur auteur;

    @BeforeEach
    void preparer() {
        // Aucun import actif ne doit gêner les tests : ceux de la base sont clos le temps du test.
        em.getEntityManager().createNativeQuery(
                "UPDATE import_job SET statut = 'ECHOUE' WHERE statut IN ('EN_ATTENTE', 'EN_COURS')").executeUpdate();
        auteur = em.persist(Utilisateur.builder().nomUtilisateur("test.import.historique").motDePasse("x").build());
    }

    private ImportJob job(StatutImport statut) {
        return em.persistAndFlush(ImportJob.builder().utilisateur(auteur).statut(statut).build());
    }

    private long compter(String sql, Integer jobId) {
        return ((Number) em.getEntityManager().createNativeQuery(sql).setParameter(1, jobId)
                .getSingleResult()).longValue();
    }

    @Test
    void historiqueEnregistreAvecSesFichiersEtSesErreursRegroupees() {
        ImportJob job = job(StatutImport.EN_COURS);
        em.persist(ImportFichier.builder().job(job).nomFichier("ACA data v1 - clerge.csv")
                .tableCible(TableImport.CLERGE.getNom()).ordre(TableImport.CLERGE.getOrdre()).lignesLues(87).build());
        em.persist(ImportFichier.builder().job(job).nomFichier("notes.txt").build());

        CollecteurErreursImport erreurs = new CollecteurErreursImport();
        erreurs.ajouter("ACA data v1 - clerge.csv", "clerge", "role_id", "Rôle inconnu", 24);
        erreurs.ajouter("ACA data v1 - clerge.csv", "clerge", "role_id", "Rôle inconnu", 70);
        erreurs.ajouterErreurFichier("notes.txt", null, "Extension non acceptée : le fichier doit être un .csv");
        erreurs.versEntites(job).forEach(em::persist);
        em.flush();
        em.clear();

        ImportJob relu = em.find(ImportJob.class, job.getId());
        assertThat(relu.getStatut()).isEqualTo(StatutImport.EN_COURS);
        assertThat(relu.getSimulation()).isFalse();
        assertThat(relu.getDateCreation()).isNotNull();
        assertThat(compter("SELECT count(*) FROM import_fichier WHERE job_id = ?1", job.getId())).isEqualTo(2);
        assertThat(compter("SELECT count(*) FROM import_erreur WHERE job_id = ?1", job.getId())).isEqualTo(2);
        Object[] erreurRole = (Object[]) em.getEntityManager().createNativeQuery(
                        "SELECT lignes, occurrences FROM import_erreur WHERE job_id = ?1 AND colonne = 'role_id'")
                .setParameter(1, job.getId()).getSingleResult();
        assertThat(erreurRole[0]).isEqualTo("24,70");
        assertThat(((Number) erreurRole[1]).intValue()).isEqualTo(2);
    }

    @Test
    void unSeulImportActifALaFois() {
        job(StatutImport.EN_COURS);

        assertThatThrownBy(() -> job(StatutImport.EN_ATTENTE)).isInstanceOf(PersistenceException.class);
    }

    @Test
    void unImportTermineNEmpechePasLeSuivant() {
        job(StatutImport.REUSSI);
        job(StatutImport.ECHOUE);

        assertThat(job(StatutImport.EN_ATTENTE).getId()).isNotNull();
    }

    @Test
    void uneErreurIdentiqueNOccupeQuUneLigneMemeSansColonne() {
        ImportJob job = job(StatutImport.EN_COURS);
        em.persistAndFlush(ImportErreur.builder().job(job).nomFichier("x.csv").description("Fichier vide").occurrences(1).build());

        assertThatThrownBy(() -> em.persistAndFlush(
                ImportErreur.builder().job(job).nomFichier("x.csv").description("Fichier vide").occurrences(1).build()))
                .isInstanceOf(PersistenceException.class);
    }

    @Test
    void supprimerUnImportSupprimeSesFichiersEtSesErreurs() {
        ImportJob job = job(StatutImport.ECHOUE);
        em.persist(ImportFichier.builder().job(job).nomFichier("role.csv").build());
        em.persist(ImportErreur.builder().job(job).nomFichier("role.csv").description("Fichier vide").occurrences(1).build());
        em.flush();
        em.clear();

        em.getEntityManager().createNativeQuery("DELETE FROM import_job WHERE id = ?1")
                .setParameter(1, job.getId()).executeUpdate();

        assertThat(compter("SELECT count(*) FROM import_fichier WHERE job_id = ?1", job.getId())).isZero();
        assertThat(compter("SELECT count(*) FROM import_erreur WHERE job_id = ?1", job.getId())).isZero();
    }
}
