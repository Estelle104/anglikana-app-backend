package com.anglikana.backoffice.sprint4;

import com.anglikana.backoffice.dto.ImportRapportDTO;
import com.anglikana.backoffice.entity.Clerge;
import com.anglikana.backoffice.repository.VerrouImportRepository;
import com.anglikana.backoffice.service.ClergeImportService;

import jakarta.persistence.Tuple;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import org.springframework.context.annotation.Import;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.TestPropertySource;

import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Tests d'intégration du sprint 4 sur la base PostgreSQL/PostGIS configurée : import CSV du clergé,
 * écriture réelle, tout ou rien, doublons contre la base et verrou applicatif. Chaque test est
 * annulé à la fin. Prérequis : rôles des migrations V4 et V5 (Doyen = 3, Diacre = 6, niveau 6).
 *
 * <p>Données fictives, préfixées « Testimport » ; téléphones en 032 (absents du jeu de test).</p>
 */
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@TestPropertySource(properties = "spring.jpa.hibernate.ddl-auto=none")
@Import({ClergeImportService.class, VerrouImportRepository.class})
class ClergeImportPostgisIntegrationTest {

    private static final String EN_TETE = "id,nom,prenom,date_naissance,hierarchie,telephone,email,role_id";

    @Autowired private TestEntityManager em;
    @Autowired private ClergeImportService clergeImportService;
    @Autowired private VerrouImportRepository verrouImportRepository;

    private static MockMultipartFile csv(String... lignes) {
        return new MockMultipartFile("fichier", "clerge.csv", "text/csv",
                (EN_TETE + "\n" + String.join("\n", lignes)).getBytes(StandardCharsets.UTF_8));
    }

    private long nombreDeClergesActifs() {
        return ((Number) em.getEntityManager()
                .createNativeQuery("SELECT count(*) FROM clerge WHERE etat = 1")
                .getSingleResult()).longValue();
    }

    /** Lignes de test en base, lues sans le filtre @SQLRestriction, avec le niveau de leur rôle. */
    @SuppressWarnings("unchecked")
    private List<Tuple> lignesDeTest() {
        em.flush();
        em.clear();
        return em.getEntityManager().createNativeQuery("""
                        SELECT c.nom, c.prenom, c.date_naissance, c.hierarchie, c.telephone, c.email,
                               c.etat, r.id AS role_id, r.niveau
                        FROM clerge c
                        LEFT JOIN role r ON r.id = c.role_id
                        WHERE c.nom LIKE 'Testimport%'
                        ORDER BY c.nom
                        """, Tuple.class)
                .getResultList();
    }

    @Test
    void importEcritChaqueLigneActiveAvecSonRole() {
        long avant = nombreDeClergesActifs();

        ImportRapportDTO rapport = clergeImportService.importer(csv(
                "101,Testimport Alpha ,Jean,12/05/1980,Doyen ,032 00 000 01,Alpha@Exemple.invalid,3",
                "102,Testimport Beta,,,Diacre,,,6"), false);

        assertThat(rapport.getNombreErreurs()).isZero();
        assertThat(rapport.getLignesCreees()).isEqualTo(2);
        assertThat(nombreDeClergesActifs()).isEqualTo(avant + 2);

        List<Tuple> lignes = lignesDeTest();
        assertThat(lignes).hasSize(2);
        Tuple alpha = lignes.get(0);
        assertThat(alpha.get("nom")).isEqualTo("Testimport Alpha");
        assertThat(alpha.get("date_naissance").toString()).isEqualTo("1980-05-12");
        assertThat(alpha.get("hierarchie")).isEqualTo("Doyen");
        assertThat(alpha.get("telephone")).isEqualTo("+261 32 00 000 01");
        assertThat(alpha.get("email")).isEqualTo("alpha@exemple.invalid");
        assertThat(((Number) alpha.get("etat")).intValue()).isEqualTo(1);
        assertThat(((Number) alpha.get("niveau")).intValue()).isEqualTo(3);

        Tuple beta = lignes.get(1);
        assertThat(((Number) beta.get("role_id")).intValue()).isEqualTo(6);
        assertThat(((Number) beta.get("niveau")).intValue()).isEqualTo(6);
        assertThat(((Number) beta.get("etat")).intValue()).isEqualTo(1);
    }

    @Test
    void uneLigneFautiveNEcritAucuneLigne() {
        long avant = nombreDeClergesActifs();

        ImportRapportDTO rapport = clergeImportService.importer(csv(
                "101,Testimport Alpha,Jean,,Doyen,,,3",
                "102,Testimport Beta,Paul,,Doyen,08 54 110 33,,3",
                "103,Testimport Gamma,Marie,,Diacre,,,6"), false);

        assertThat(rapport.getNombreErreurs()).isEqualTo(1);
        assertThat(rapport.getLignesCreees()).isZero();
        assertThat(nombreDeClergesActifs()).isEqualTo(avant);
        assertThat(lignesDeTest()).isEmpty();
    }

    @Test
    void laSimulationNEcritRien() {
        long avant = nombreDeClergesActifs();

        ImportRapportDTO rapport = clergeImportService.importer(csv("101,Testimport Alpha,Jean,,Doyen,,,3"), true);

        assertThat(rapport.getNombreErreurs()).isZero();
        assertThat(nombreDeClergesActifs()).isEqualTo(avant);
    }

    @Test
    void unMembreActifDejaEnBaseEstUnDoublon() {
        em.persistAndFlush(Clerge.builder().nom("Testimport Existant").prenom("Jean").build());
        long avant = nombreDeClergesActifs();

        ImportRapportDTO rapport = clergeImportService.importer(csv(
                "101,TESTIMPORT EXISTANT,jean,,Doyen,,,3",
                "102,Testimport Nouveau,Paul,,Doyen,,,3"), false);

        assertThat(rapport.getNombreErreurs()).isEqualTo(1);
        assertThat(rapport.getErreurs().get(0).getLignes()).isEqualTo("2");
        assertThat(nombreDeClergesActifs()).isEqualTo(avant);
    }

    @Test
    void rejouerLeMemeFichierNeCreeRienDePlus() {
        MockMultipartFile fichier = csv("101,Testimport Alpha,Jean,,Doyen,032 00 000 02,,3");
        clergeImportService.importer(fichier, false);
        em.flush();
        long apresPremierImport = nombreDeClergesActifs();

        ImportRapportDTO rejeu = clergeImportService.importer(fichier, false);

        assertThat(rejeu.getLignesCreees()).isZero();
        assertThat(rejeu.getNombreErreurs()).isEqualTo(2);
        assertThat(nombreDeClergesActifs()).isEqualTo(apresPremierImport);
    }

    @Test
    void unMembreSupprimeNEstPasUnDoublon() {
        Clerge supprime = em.persistAndFlush(Clerge.builder().nom("Testimport Supprime").prenom("Jean").build());
        em.getEntityManager().createNativeQuery("UPDATE clerge SET etat = -1 WHERE id = :id")
                .setParameter("id", supprime.getId())
                .executeUpdate();
        em.clear();

        ImportRapportDTO rapport = clergeImportService.importer(csv("101,Testimport Supprime,Jean,,Doyen,,,3"), false);

        assertThat(rapport.getNombreErreurs()).isZero();
        assertThat(rapport.getLignesCreees()).isEqualTo(1);
    }

    @Test
    void leVerrouApplicatifSePrendDansLaTransaction() {
        verrouImportRepository.verrouiller(VerrouImportRepository.CLE_IMPORT_CLERGE);
        // Réentrant pour la même transaction : un second appel ne bloque pas.
        verrouImportRepository.verrouiller(VerrouImportRepository.CLE_IMPORT_CLERGE);
    }
}
