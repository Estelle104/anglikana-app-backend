package com.anglikana.backoffice.sprint4;

import com.anglikana.backoffice.config.ImportAsyncConfig;
import com.anglikana.backoffice.dto.ImportErreurDTO;
import com.anglikana.backoffice.dto.ImportFichierDTO;
import com.anglikana.backoffice.dto.ImportJobDTO;
import com.anglikana.backoffice.dto.PageDTO;
import com.anglikana.backoffice.entity.StatutImport;
import com.anglikana.backoffice.repository.ReferencesImportRepository;
import com.anglikana.backoffice.repository.VerrouImportRepository;
import com.anglikana.backoffice.service.ClergeImportHandler;
import com.anglikana.backoffice.service.DioceseImportHandler;
import com.anglikana.backoffice.service.DistrictImportHandler;
import com.anglikana.backoffice.service.EgliseImportHandler;
import com.anglikana.backoffice.service.HoraireCulteImportHandler;
import com.anglikana.backoffice.service.ImportCsvException;
import com.anglikana.backoffice.service.ImportExecuteur;
import com.anglikana.backoffice.service.ImportService;
import com.anglikana.backoffice.service.LecteurCsv.FichierSource;
import com.anglikana.backoffice.service.ParoisseImportHandler;
import com.anglikana.backoffice.service.PhotoImportHandler;
import com.anglikana.backoffice.service.RegionImportHandler;
import com.anglikana.backoffice.service.RessourceImportHandler;
import com.anglikana.backoffice.service.RoleImportHandler;
import com.anglikana.backoffice.service.TypeRessourceImportHandler;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.context.annotation.Import;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.TestPropertySource;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import javax.sql.DataSource;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Jobs de l'import généralisé sur la base PostgreSQL configurée, avec le vrai pool de threads :
 * exécution en arrière-plan, historique (job, fichiers, erreurs regroupées), refus 400 et 409, reprise
 * des imports interrompus. Hors transaction de test (le job s'exécute dans un autre thread) : les
 * lignes créées (« Testservice ») et les imports de l'utilisateur de test sont supprimés à la fin.
 */
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@TestPropertySource(properties = "spring.jpa.hibernate.ddl-auto=none")
@Transactional(propagation = Propagation.NOT_SUPPORTED)
@Import({ImportAsyncConfig.class, ImportService.class, ImportExecuteur.class, ReferencesImportRepository.class,
        VerrouImportRepository.class, RoleImportHandler.class, TypeRessourceImportHandler.class,
        ClergeImportHandler.class, DioceseImportHandler.class, RegionImportHandler.class, DistrictImportHandler.class,
        ParoisseImportHandler.class, EgliseImportHandler.class, RessourceImportHandler.class,
        HoraireCulteImportHandler.class, PhotoImportHandler.class})
class ImportServicePostgisIntegrationTest {

    private static final String AUTEUR = "test.import.service";
    private static final String PHOTO_EGLISE = "2,https://example.com/Testservice-2.jpg,,,eglise,901";
    /** Marque d'un rôle Évêque créé par le test (base sans jeu de démonstration), supprimé à la fin. */
    private static final String ROLE_DU_TEST = "Testservice : rôle créé par le test";

    @Autowired private ImportService importService;
    @Autowired private DataSource dataSource;

    private void executer(String sql) throws SQLException {
        try (Connection connexion = dataSource.getConnection(); Statement requete = connexion.createStatement()) {
            requete.executeUpdate(sql);
        }
    }

    private long compter(String sql) throws SQLException {
        try (Connection connexion = dataSource.getConnection();
             Statement requete = connexion.createStatement();
             ResultSet resultat = requete.executeQuery(sql)) {
            resultat.next();
            return resultat.getLong(1);
        }
    }

    private int jobActifDeTest(String statut) throws SQLException {
        try (Connection connexion = dataSource.getConnection();
             PreparedStatement requete = connexion.prepareStatement("""
                     INSERT INTO import_job (statut, utilisateur_id)
                     SELECT ?, id FROM utilisateur WHERE nom_utilisateur = ? RETURNING id""")) {
            requete.setString(1, statut);
            requete.setString(2, AUTEUR);
            try (ResultSet resultat = requete.executeQuery()) {
                resultat.next();
                return resultat.getInt(1);
            }
        }
    }

    @BeforeEach
    void preparer() throws SQLException {
        nettoyer();
        executer("UPDATE import_job SET statut = 'ECHOUE' WHERE statut IN ('EN_ATTENTE', 'EN_COURS')");
        executer("INSERT INTO utilisateur (nom_utilisateur, mot_de_passe) VALUES ('" + AUTEUR + "', 'x')");
        // Le lot réutilise le rôle Évêque (niveau 1) : il est créé s'il manque.
        executer("INSERT INTO role (nom, niveau, description) SELECT 'Évêque', 1, '" + ROLE_DU_TEST + "' "
                + "WHERE NOT EXISTS (SELECT 1 FROM role WHERE niveau = 1)");
    }

    @AfterEach
    void nettoyer() throws SQLException {
        for (String sql : new String[] {
                "DELETE FROM import_job WHERE utilisateur_id IN (SELECT id FROM utilisateur WHERE nom_utilisateur = '" + AUTEUR + "')",
                "DELETE FROM utilisateur WHERE nom_utilisateur = '" + AUTEUR + "'",
                "DELETE FROM photo WHERE url LIKE '%Testservice%'",
                "DELETE FROM horaire_culte WHERE libelle LIKE 'Testservice%'",
                "DELETE FROM ressource WHERE nom LIKE 'Testservice%'",
                "DELETE FROM eglise WHERE nom LIKE 'Testservice%'",
                "DELETE FROM paroisse WHERE nom LIKE 'Testservice%'",
                "DELETE FROM district WHERE nom LIKE 'Testservice%'",
                "DELETE FROM region WHERE nom LIKE 'Testservice%'",
                "DELETE FROM diocese WHERE nom LIKE 'Testservice%'",
                "DELETE FROM clerge WHERE nom LIKE 'Testservice%'",
                "DELETE FROM type_ressource WHERE nom LIKE 'Testservice%'",
                "DELETE FROM role WHERE nom LIKE 'Testservice%'",
                "DELETE FROM role WHERE description = '" + ROLE_DU_TEST + "'"}) {
            executer(sql);
        }
    }

    private static List<MultipartFile> multipart(List<FichierSource> sources) {
        List<MultipartFile> fichiers = new ArrayList<>();
        sources.forEach(source -> fichiers.add(new MockMultipartFile("fichiers", source.nom(), "text/csv", source.contenu())));
        return fichiers;
    }

    /** Attend la fin du job (30 secondes au plus). */
    private ImportJobDTO attendreLaFin(Integer id) throws InterruptedException {
        for (int essai = 0; essai < 300; essai++) {
            ImportJobDTO job = importService.trouver(id).orElseThrow();
            if (!job.getStatut().estActif()) {
                return job;
            }
            Thread.sleep(100);
        }
        throw new AssertionError("Import " + id + " non terminé après 30 secondes");
    }

    @Test
    void importReelExecuteEnArrierePlanEtHistorise() throws Exception {
        ImportJobDTO cree = importService.lancer(multipart(ImportEcriturePostgisIntegrationTest.lotComplet("Testservice",
                PHOTO_EGLISE)), false, AUTEUR);
        assertThat(cree.getAuteur()).isEqualTo(AUTEUR);

        ImportJobDTO job = attendreLaFin(cree.getId());

        assertThat(job.getStatut()).isEqualTo(StatutImport.REUSSI);
        assertThat(job.getDateDebut()).isNotNull();
        assertThat(job.getDateFin()).isNotNull();
        assertThat(job.getLignesLues()).isEqualTo(14);
        assertThat(job.getLignesCreees()).isEqualTo(13);
        assertThat(job.getNombreErreurs()).isZero();
        assertThat(job.getMessage()).isEqualTo("13 ligne(s) créée(s).");
        assertThat(job.getFichiers()).extracting(ImportFichierDTO::getTable).containsExactly("role", "type_ressource",
                "clerge", "diocese", "region", "district", "paroisse", "eglise", "ressource", "horaire_culte", "photo");
        assertThat(job.getFichiers().get(0).getLignesLues()).isEqualTo(2);
        assertThat(job.getFichiers().get(0).getLignesCreees()).isEqualTo(1);
        assertThat(compter("SELECT count(*) FROM eglise WHERE nom = 'Testservice Eglise'")).isEqualTo(1);
        assertThat(importService.erreurs(cree.getId(), 0, 20).orElseThrow().getTotalElements()).isZero();

        PageDTO<ImportJobDTO> historique = importService.lister(0, 500, StatutImport.REUSSI);
        assertThat(historique.getTaille()).isEqualTo(ImportService.TAILLE_MAX);
        assertThat(historique.getElements().get(0).getId()).isEqualTo(cree.getId());
    }

    @Test
    void importEnErreurHistoriseLesErreursRegroupeesSansRienEcrire() throws Exception {
        List<FichierSource> sources = new ArrayList<>(ImportEcriturePostgisIntegrationTest.lotComplet("Testservice",
                "2,https://example.com/Testservice-2.jpg,,,paroisse,901"));
        sources.add(new FichierSource("notes.txt", "x".getBytes(StandardCharsets.UTF_8)));
        sources.add(new FichierSource("diocese-bis.csv",
                "id,nom,carte_qgis,presentation,coordonnees,responsable_id\n".getBytes(StandardCharsets.UTF_8)));

        ImportJobDTO job = attendreLaFin(importService.lancer(multipart(sources), false, AUTEUR).getId());

        assertThat(job.getStatut()).isEqualTo(StatutImport.ECHOUE);
        assertThat(job.getLignesCreees()).isZero();
        assertThat(job.getNombreErreurs()).isEqualTo(3);
        assertThat(job.getMessage()).startsWith("3 erreur(s) : rien n'a été écrit");
        assertThat(job.getFichiers()).hasSize(13);
        assertThat(job.getFichiers()).filteredOn(fichier -> fichier.getNomFichier().equals("notes.txt"))
                .singleElement().satisfies(fichier -> assertThat(fichier.getTable()).isNull());
        assertThat(compter("SELECT count(*) FROM diocese WHERE nom LIKE 'Testservice%'")).isZero();

        List<ImportErreurDTO> erreurs = importService.erreurs(job.getId(), 0, 20).orElseThrow().getElements();
        assertThat(erreurs).extracting(ImportErreurDTO::getNomFichier, ImportErreurDTO::getColonne, ImportErreurDTO::getLignes)
                .containsExactly(
                        org.assertj.core.groups.Tuple.tuple("diocese-bis.csv", null, null),
                        org.assertj.core.groups.Tuple.tuple("notes.txt", null, null),
                        org.assertj.core.groups.Tuple.tuple("photos.csv", "type_entite", "3"));
        assertThat(erreurs.get(0).getTable()).isEqualTo("diocese");
    }

    @Test
    void unSeulImportActifALaFois() throws SQLException {
        jobActifDeTest("EN_COURS");

        assertThatThrownBy(() -> importService.lancer(multipart(ImportEcriturePostgisIntegrationTest.lotComplet(
                "Testservice", PHOTO_EGLISE)), true, AUTEUR))
                .isInstanceOf(ImportCsvException.class)
                .satisfies(e -> assertThat(((ImportCsvException) e).getStatut()).isEqualTo(409));
    }

    @Test
    void aucunFichierRefuse() {
        MockMultipartFile vide = new MockMultipartFile("fichiers", "", "text/csv", new byte[0]);

        assertThatThrownBy(() -> importService.lancer(List.of(vide), false, AUTEUR))
                .isInstanceOf(ImportCsvException.class)
                .satisfies(e -> assertThat(((ImportCsvException) e).getStatut()).isEqualTo(400));
        assertThatThrownBy(() -> importService.lancer(null, false, AUTEUR)).isInstanceOf(ImportCsvException.class);
    }

    @Test
    void importsInterrompusParUnArretPassentEnEchec() throws SQLException {
        int id = jobActifDeTest("EN_ATTENTE");

        assertThat(importService.interrompreLesImportsEnCours()).isEqualTo(1);

        ImportJobDTO job = importService.trouver(id).orElseThrow();
        assertThat(job.getStatut()).isEqualTo(StatutImport.ECHOUE);
        assertThat(job.getMessage()).startsWith("Import interrompu par un arrêt du serveur");
        assertThat(job.getDateFin()).isNotNull();
    }
}
