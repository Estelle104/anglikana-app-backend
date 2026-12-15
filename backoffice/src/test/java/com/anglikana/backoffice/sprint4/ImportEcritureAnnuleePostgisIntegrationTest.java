package com.anglikana.backoffice.sprint4;

import com.anglikana.backoffice.config.ImportAsyncConfig;
import com.anglikana.backoffice.entity.Photo;
import com.anglikana.backoffice.repository.PhotoRepository;
import com.anglikana.backoffice.repository.ReferencesImportRepository;
import com.anglikana.backoffice.repository.VerrouImportRepository;
import com.anglikana.backoffice.service.ClergeImportHandler;
import com.anglikana.backoffice.service.DioceseImportHandler;
import com.anglikana.backoffice.service.DistrictImportHandler;
import com.anglikana.backoffice.service.EgliseImportHandler;
import com.anglikana.backoffice.service.HoraireCulteImportHandler;
import com.anglikana.backoffice.service.ImportExecuteur;
import com.anglikana.backoffice.service.LiaisonImport;
import com.anglikana.backoffice.service.LigneValidee;
import com.anglikana.backoffice.service.ParoisseImportHandler;
import com.anglikana.backoffice.service.PhotoImportHandler;
import com.anglikana.backoffice.service.RegionImportHandler;
import com.anglikana.backoffice.service.RessourceImportHandler;
import com.anglikana.backoffice.service.RoleImportHandler;
import com.anglikana.backoffice.service.TypeRessourceImportHandler;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.TestPropertySource;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Tout ou rien face à une panne pendant l'écriture : l'écriture des photos (dernière table) échoue
 * après celle des dix autres tables, et tout est annulé. Le test tourne <b>hors</b> de la transaction
 * de test habituelle, pour que l'import ait sa propre transaction ; s'il échouait, les lignes
 * « Testannule » restantes seraient supprimées à la fin.
 */
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@TestPropertySource(properties = "spring.jpa.hibernate.ddl-auto=none")
@Transactional(propagation = Propagation.NOT_SUPPORTED)
@Import({ImportAsyncConfig.class, ImportExecuteur.class, ReferencesImportRepository.class, VerrouImportRepository.class,
        RoleImportHandler.class, TypeRessourceImportHandler.class, ClergeImportHandler.class,
        DioceseImportHandler.class, RegionImportHandler.class, DistrictImportHandler.class,
        ParoisseImportHandler.class, EgliseImportHandler.class, RessourceImportHandler.class,
        HoraireCulteImportHandler.class, ImportEcritureAnnuleePostgisIntegrationTest.PhotosEnPanne.class})
class ImportEcritureAnnuleePostgisIntegrationTest {

    @Autowired private ImportExecuteur importExecuteur;
    @Autowired private DataSource dataSource;

    /** Remplace le traitement des photos : l'écriture échoue. */
    @TestConfiguration
    static class PhotosEnPanne {

        @Bean
        PhotoImportHandler photoImportHandler(PhotoRepository photoRepository) {
            return new PhotoImportHandler(photoRepository) {
                @Override
                protected void lier(LigneValidee<Photo> ligne, LiaisonImport liaison) {
                    throw new IllegalStateException("Panne simulée pendant l'écriture des photos");
                }
            };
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

    private long lignesDeTest() throws SQLException {
        return compter("""
                SELECT (SELECT count(*) FROM role WHERE nom LIKE 'Testannule%')
                     + (SELECT count(*) FROM type_ressource WHERE nom LIKE 'Testannule%')
                     + (SELECT count(*) FROM clerge WHERE nom LIKE 'Testannule%')
                     + (SELECT count(*) FROM diocese WHERE nom LIKE 'Testannule%')
                     + (SELECT count(*) FROM region WHERE nom LIKE 'Testannule%')
                     + (SELECT count(*) FROM district WHERE nom LIKE 'Testannule%')
                     + (SELECT count(*) FROM paroisse WHERE nom LIKE 'Testannule%')
                     + (SELECT count(*) FROM eglise WHERE nom LIKE 'Testannule%')
                     + (SELECT count(*) FROM ressource WHERE nom LIKE 'Testannule%')
                     + (SELECT count(*) FROM horaire_culte WHERE libelle LIKE 'Testannule%')
                """);
    }

    /** Filet de sécurité : ne laisse aucune ligne de test si l'annulation ne s'est pas faite. */
    @AfterEach
    void nettoyer() throws SQLException {
        try (Connection connexion = dataSource.getConnection(); Statement requete = connexion.createStatement()) {
            for (String sql : new String[] {
                    "DELETE FROM photo WHERE url LIKE '%Testannule%'",
                    "DELETE FROM horaire_culte WHERE libelle LIKE 'Testannule%'",
                    "DELETE FROM ressource WHERE nom LIKE 'Testannule%'",
                    "DELETE FROM eglise WHERE nom LIKE 'Testannule%'",
                    "DELETE FROM paroisse WHERE nom LIKE 'Testannule%'",
                    "DELETE FROM district WHERE nom LIKE 'Testannule%'",
                    "DELETE FROM region WHERE nom LIKE 'Testannule%'",
                    "DELETE FROM diocese WHERE nom LIKE 'Testannule%'",
                    "DELETE FROM clerge WHERE nom LIKE 'Testannule%'",
                    "DELETE FROM type_ressource WHERE nom LIKE 'Testannule%'",
                    "DELETE FROM role WHERE nom LIKE 'Testannule%'"}) {
                requete.executeUpdate(sql);
            }
        }
    }

    @Test
    void unePanneEnFinDEcritureAnnuleToutesLesTables() throws SQLException {
        long roles = compter("SELECT count(*) FROM role");

        assertThatThrownBy(() -> importExecuteur.importer(ImportEcriturePostgisIntegrationTest.lotComplet("Testannule",
                "2,https://example.com/Testannule-2.jpg,,,eglise,901"), false))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("Panne simulée pendant l'écriture des photos");

        assertThat(lignesDeTest()).isZero();
        assertThat(compter("SELECT count(*) FROM role")).isEqualTo(roles);
    }
}
