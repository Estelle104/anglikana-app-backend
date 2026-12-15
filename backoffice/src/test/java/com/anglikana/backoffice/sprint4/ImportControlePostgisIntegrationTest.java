package com.anglikana.backoffice.sprint4;

import com.anglikana.backoffice.config.ImportAsyncConfig;
import com.anglikana.backoffice.entity.ImportErreur;
import com.anglikana.backoffice.repository.ReferencesImportRepository;
import com.anglikana.backoffice.repository.VerrouImportRepository;
import com.anglikana.backoffice.service.ClergeImportHandler;
import com.anglikana.backoffice.service.DioceseImportHandler;
import com.anglikana.backoffice.service.DistrictImportHandler;
import com.anglikana.backoffice.service.EgliseImportHandler;
import com.anglikana.backoffice.service.HoraireCulteImportHandler;
import com.anglikana.backoffice.service.ImportExecuteur;
import com.anglikana.backoffice.service.ImportExecuteur.ResultatControle;
import com.anglikana.backoffice.service.LecteurCsv.FichierSource;
import com.anglikana.backoffice.service.LigneValidee;
import com.anglikana.backoffice.service.LigneValidee.Cible;
import com.anglikana.backoffice.service.ParoisseImportHandler;
import com.anglikana.backoffice.service.PhotoImportHandler;
import com.anglikana.backoffice.service.RegionImportHandler;
import com.anglikana.backoffice.service.RessourceImportHandler;
import com.anglikana.backoffice.service.RoleImportHandler;
import com.anglikana.backoffice.service.TableImport;
import com.anglikana.backoffice.service.TypeRessourceImportHandler;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.TestPropertySource;

import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Phases « valeurs » et « références » de l'import généralisé sur la base PostgreSQL configurée :
 * références vers des lignes actives en base, doublons contre la base, réutilisation des rôles, et
 * aucune écriture. Chaque test est annulé à la fin. Données fictives, préfixées « Testcontrole ».
 */
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@TestPropertySource(properties = "spring.jpa.hibernate.ddl-auto=none")
@Import({ImportAsyncConfig.class, ImportExecuteur.class, ReferencesImportRepository.class, VerrouImportRepository.class, RoleImportHandler.class,
        TypeRessourceImportHandler.class, ClergeImportHandler.class, DioceseImportHandler.class,
        RegionImportHandler.class, DistrictImportHandler.class, ParoisseImportHandler.class,
        EgliseImportHandler.class, RessourceImportHandler.class, HoraireCulteImportHandler.class,
        PhotoImportHandler.class})
class ImportControlePostgisIntegrationTest {

    private static final String EN_TETE_REGION = "id,nom,carte_qgis,diocese_id,responsable_id";

    @Autowired private TestEntityManager em;
    @Autowired private ImportExecuteur importExecuteur;

    private int dioceseActif;
    private int dioceseSupprime;

    @BeforeEach
    void preparer() {
        dioceseActif = inserer("INSERT INTO diocese (nom) VALUES ('Testcontrole Actif') RETURNING id");
        dioceseSupprime = inserer("INSERT INTO diocese (nom, etat) VALUES ('Testcontrole Supprime', -1) RETURNING id");
        inserer("INSERT INTO region (nom, diocese_id) VALUES ('Testcontrole Nord', " + dioceseActif + ") RETURNING id");
        // Rôles supposés en base (créés s'ils manquent : base sans jeu de démonstration), annulés à la fin.
        roleSiAbsent("Évêque", 1);
        roleSiAbsent("Diacre", 6);
    }

    private void roleSiAbsent(String nom, int niveau) {
        em.getEntityManager().createNativeQuery("INSERT INTO role (nom, niveau) SELECT :nom, :niveau "
                        + "WHERE NOT EXISTS (SELECT 1 FROM role WHERE niveau = :niveau)")
                .setParameter("nom", nom).setParameter("niveau", niveau).executeUpdate();
    }

    private int inserer(String sql) {
        return ((Number) em.getEntityManager().createNativeQuery(sql).getSingleResult()).intValue();
    }

    private long compter(String table) {
        return ((Number) em.getEntityManager().createNativeQuery("SELECT count(*) FROM " + table)
                .getSingleResult()).longValue();
    }

    private ResultatControle controler(String nom, String contenu) {
        return importExecuteur.controler(List.of(new FichierSource(nom, contenu.getBytes(StandardCharsets.UTF_8))));
    }

    private static List<String> erreurs(ResultatControle resultat) {
        return resultat.erreurs().versEntites(null).stream()
                .map(ImportErreur::getColonne)
                .map(colonne -> colonne + "")
                .toList();
    }

    @Test
    void referenceVersUneLigneActiveEnBaseSeulement() {
        ResultatControle resultat = controler("region.csv", EN_TETE_REGION + "\n"
                + "1,Testcontrole Sud,," + dioceseActif + ",\n"
                + "2,Testcontrole Est,," + dioceseSupprime + ",\n");

        LigneValidee<?> sud = resultat.lignes().get(TableImport.REGION).get(0);
        assertThat(sud.cible("diocese_id")).isEqualTo(Cible.enBase(TableImport.DIOCESE, dioceseActif));
        assertThat(resultat.erreurs().versEntites(null)).singleElement().satisfies(erreur -> {
            assertThat(erreur.getColonne()).isEqualTo("diocese_id");
            assertThat(erreur.getLignes()).isEqualTo("3");
            assertThat(erreur.getDescription()).startsWith("Introuvable en base");
        });
    }

    @Test
    void doublonAvecUneLigneEnBaseSousLeMemeParent() {
        ResultatControle resultat = controler("region.csv", EN_TETE_REGION + "\n"
                + "1,TESTCONTROLE NORD,," + dioceseActif + ",\n");

        assertThat(resultat.erreurs().versEntites(null)).singleElement().satisfies(erreur -> {
            assertThat(erreur.getColonne()).isEqualTo("nom, diocese_id");
            assertThat(erreur.getDescription()).startsWith("Déjà présent en base");
        });
    }

    @Test
    void rolesDeLaBaseReutilisesEtRienNEstEcrit() {
        long roles = compter("role");
        long regions = compter("region");

        ResultatControle resultat = controler("role.csv", "id,nom,niveau,description\n1,Évêque,1,\n6,diacre,6,\n");

        assertThat(erreurs(resultat)).isEmpty();
        assertThat(resultat.lignes().get(TableImport.ROLE)).extracting(LigneValidee::getIdBaseReutilise)
                .doesNotContainNull();
        assertThat(compter("role")).isEqualTo(roles);
        assertThat(compter("region")).isEqualTo(regions);
    }
}
