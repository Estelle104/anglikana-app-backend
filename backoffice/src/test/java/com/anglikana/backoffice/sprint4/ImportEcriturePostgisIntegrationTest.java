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
import com.anglikana.backoffice.service.ImportExecuteur.ResultatImport;
import com.anglikana.backoffice.service.LecteurCsv.FichierSource;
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
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Écriture de l'import généralisé sur la base PostgreSQL configurée : lot complet des 11 tables
 * écrit avec des identifiants générés et ses relations, tout ou rien, réimport refusé, simulation.
 * Chaque test est annulé à la fin. Données fictives, préfixées « Testecriture ».
 */
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@TestPropertySource(properties = "spring.jpa.hibernate.ddl-auto=none")
@Import({ImportAsyncConfig.class, ImportExecuteur.class, ReferencesImportRepository.class, VerrouImportRepository.class,
        RoleImportHandler.class, TypeRessourceImportHandler.class, ClergeImportHandler.class,
        DioceseImportHandler.class, RegionImportHandler.class, DistrictImportHandler.class,
        ParoisseImportHandler.class, EgliseImportHandler.class, RessourceImportHandler.class,
        HoraireCulteImportHandler.class, PhotoImportHandler.class})
class ImportEcriturePostgisIntegrationTest {

    @Autowired private TestEntityManager em;
    @Autowired private ImportExecuteur importExecuteur;

    /** Le lot réutilise le rôle Évêque (niveau 1) : créé s'il manque (base sans jeu de démonstration), annulé à la fin. */
    @BeforeEach
    void preparer() {
        em.getEntityManager().createNativeQuery("INSERT INTO role (nom, niveau) SELECT 'Évêque', 1 "
                + "WHERE NOT EXISTS (SELECT 1 FROM role WHERE niveau = 1)").executeUpdate();
    }

    /** Lot des 11 tables ; les id du fichier (901, 55…) ne sont jamais ceux de la base. */
    static List<FichierSource> lotComplet(String prefixe, String lignePhotoEglise) {
        List<FichierSource> lot = new ArrayList<>();
        lot.add(csv("role.csv", "id,nom,niveau,description", "1,Évêque,1,", "97," + prefixe + " Role,97,"));
        lot.add(csv("type_ressource.csv", "id,nom", "1," + prefixe + " Type"));
        lot.add(csv("clerge.csv", "id,nom,prenom,date_naissance,hierarchie,telephone,email,role_id",
                "901," + prefixe + " Alpha,Jean,,eveque,032 00 000 91,,1",
                "902," + prefixe + " Beta,,,"  + prefixe.toLowerCase() + " role,,,97"));
        lot.add(csv("diocese.csv", "id,nom,carte_qgis,presentation,coordonnees,responsable_id",
                "901," + prefixe + " Diocese,\"POLYGON((47 -19, 48 -19, 48 -18, 47 -18, 47 -19))\",,,901"));
        lot.add(csv("region.csv", "id,nom,carte_qgis,diocese_id,responsable_id", "901," + prefixe + " Region,,901,902"));
        lot.add(csv("district.csv", "id,nom,carte_qgis,region_id,responsable_id", "901," + prefixe + " District,,901,"));
        lot.add(csv("paroisse.csv", "id,nom,carte_qgis,district_id,responsable_id", "901," + prefixe + " Paroisse,,901,"));
        lot.add(csv("eglise.csv", "id,nom,adresse,localisation,historique,paroisse_id,responsable_id,lien_facebook",
                "901," + prefixe + " Eglise,,POINT(47.5 -18.9),,901,902,"));
        lot.add(csv("ressource.csv", "id,nom,adresse,localisation,type_id,eglise_id,responsable_id",
                "55," + prefixe + " Ecole,,,1,901,"));
        lot.add(csv("horaire_culte.csv", "id,jour,libelle,debut,fin,eglise_id", "," + "dimanche," + prefixe + ",08:00,10:00,901"));
        lot.add(csv("photos.csv", "id,url,description,date_ajout,type_entite,entite_id",
                "1,https://example.com/" + prefixe + "-1.jpg,,2026-11-16,ressource,55", lignePhotoEglise));
        return lot;
    }

    private static FichierSource csv(String nom, String enTete, String... lignes) {
        return new FichierSource(nom, (enTete + "\n" + String.join("\n", lignes) + "\n").getBytes(StandardCharsets.UTF_8));
    }

    private Object valeur(String sql) {
        return em.getEntityManager().createNativeQuery(sql).getSingleResult();
    }

    private long compter(String sql) {
        return ((Number) valeur(sql)).longValue();
    }

    /** Lignes « Testecriture » de chacune des tables (rôles et types compris). */
    private long lignesDeTest() {
        return compter("""
                SELECT (SELECT count(*) FROM role WHERE nom LIKE 'Testecriture%')
                     + (SELECT count(*) FROM type_ressource WHERE nom LIKE 'Testecriture%')
                     + (SELECT count(*) FROM clerge WHERE nom LIKE 'Testecriture%')
                     + (SELECT count(*) FROM diocese WHERE nom LIKE 'Testecriture%')
                     + (SELECT count(*) FROM region WHERE nom LIKE 'Testecriture%')
                     + (SELECT count(*) FROM district WHERE nom LIKE 'Testecriture%')
                     + (SELECT count(*) FROM paroisse WHERE nom LIKE 'Testecriture%')
                     + (SELECT count(*) FROM eglise WHERE nom LIKE 'Testecriture%')
                     + (SELECT count(*) FROM ressource WHERE nom LIKE 'Testecriture%')
                     + (SELECT count(*) FROM horaire_culte WHERE libelle LIKE 'Testecriture%')
                     + (SELECT count(*) FROM photo WHERE url LIKE '%Testecriture%')
                """);
    }

    private static final String PHOTO_EGLISE = "2,https://example.com/Testecriture-2.jpg,,,eglise,901";

    @Test
    void lotCompletEcritAvecIdentifiantsGeneresEtRelations() {
        long roles = compter("SELECT count(*) FROM role");

        ResultatImport resultat = importExecuteur.importer(lotComplet("Testecriture", PHOTO_EGLISE), false);

        assertThat(resultat.controle().erreurs().versEntites(null)).extracting(ImportErreur::getDescription).isEmpty();
        assertThat(resultat.ecrit()).isTrue();
        assertThat(resultat.lignesCreees()).containsEntry(TableImport.ROLE, 1).containsEntry(TableImport.CLERGE, 2)
                .containsEntry(TableImport.PHOTO, 2).hasSize(11);
        assertThat(resultat.totalLignesCreees()).isEqualTo(13);
        assertThat(lignesDeTest()).isEqualTo(13);
        // Évêque réutilisé : un seul rôle créé.
        assertThat(compter("SELECT count(*) FROM role")).isEqualTo(roles + 1);

        Object[] alpha = (Object[]) valeur("""
                SELECT r.nom, c.hierarchie, c.telephone, c.etat FROM clerge c JOIN role r ON r.id = c.role_id
                WHERE c.nom = 'Testecriture Alpha'""");
        assertThat(alpha).containsExactly("Évêque", "Évêque", "+261 32 00 000 91", (short) 1);
        assertThat(valeur("""
                SELECT r.niveau FROM clerge c JOIN role r ON r.id = c.role_id WHERE c.nom = 'Testecriture Beta'"""))
                .isEqualTo(97);

        Object[] chaine = (Object[]) valeur("""
                SELECT d.nom, resp_d.nom, ST_AsText(d.carte_qgis), resp_r.nom, ST_AsText(e.localisation), d.id
                FROM eglise e
                JOIN paroisse p ON p.id = e.paroisse_id
                JOIN district di ON di.id = p.district_id
                JOIN region r ON r.id = di.region_id
                JOIN diocese d ON d.id = r.diocese_id
                JOIN clerge resp_d ON resp_d.id = d.responsable_id
                JOIN clerge resp_r ON resp_r.id = r.responsable_id
                WHERE e.nom = 'Testecriture Eglise'""");
        assertThat(chaine[0]).isEqualTo("Testecriture Diocese");
        assertThat(chaine[1]).isEqualTo("Testecriture Alpha");
        assertThat((String) chaine[2]).startsWith("POLYGON((47 -19");
        assertThat(chaine[3]).isEqualTo("Testecriture Beta");
        assertThat(chaine[4]).isEqualTo("POINT(47.5 -18.9)");
        assertThat(((Number) chaine[5]).intValue()).isNotEqualTo(901);

        assertThat(compter("""
                SELECT count(*) FROM photo p JOIN ressource r ON r.id = p.entite_id JOIN type_ressource t ON t.id = r.type_id
                WHERE p.type_entite = 'ressource' AND r.nom = 'Testecriture Ecole' AND t.nom = 'Testecriture Type'
                """)).isEqualTo(1);
        assertThat(compter("""
                SELECT count(*) FROM photo p JOIN eglise e ON e.id = p.entite_id
                WHERE p.type_entite = 'eglise' AND e.nom = 'Testecriture Eglise' AND p.date_ajout = CURRENT_DATE
                """)).isEqualTo(1);
        assertThat(compter("""
                SELECT count(*) FROM horaire_culte h JOIN eglise e ON e.id = h.eglise_id
                WHERE e.nom = 'Testecriture Eglise' AND h.jour = 'Dimanche' AND h.debut = '08:00'
                """)).isEqualTo(1);
    }

    @Test
    void uneErreurDansLeDernierFichierNEcritRienDansAucuneTable() {
        long roles = compter("SELECT count(*) FROM role");

        ResultatImport resultat = importExecuteur.importer(lotComplet("Testecriture",
                "2,https://example.com/Testecriture-2.jpg,,,paroisse,901"), false);

        assertThat(resultat.ecrit()).isFalse();
        assertThat(resultat.lignesCreees()).isEmpty();
        assertThat(resultat.controle().erreurs().versEntites(null)).singleElement()
                .satisfies(erreur -> assertThat(erreur.getColonne()).isEqualTo("type_entite"));
        assertThat(lignesDeTest()).isZero();
        assertThat(compter("SELECT count(*) FROM role")).isEqualTo(roles);
    }

    @Test
    void reimportDuMemeLotRefusePourDoublons() {
        importExecuteur.importer(lotComplet("Testecriture", PHOTO_EGLISE), false);
        long apresPremierImport = lignesDeTest();

        ResultatImport rejeu = importExecuteur.importer(lotComplet("Testecriture", PHOTO_EGLISE), false);

        assertThat(rejeu.ecrit()).isFalse();
        assertThat(lignesDeTest()).isEqualTo(apresPremierImport);
        List<String> tablesEnDoublon = rejeu.controle().erreurs().versEntites(null).stream()
                .filter(erreur -> erreur.getDescription().startsWith("Déjà présent en base"))
                .map(ImportErreur::getTableCible)
                .distinct()
                .toList();
        // Les références du rejeu visent les lignes du lot : seules les tables sans parent, ou dont le
        // parent est en base, peuvent être comparées à la base.
        assertThat(tablesEnDoublon).containsExactlyInAnyOrder("clerge", "diocese");
        // Rôle et type de ressource créés au premier import : réutilisés, sans erreur.
        assertThat(rejeu.controle().erreurs().versEntites(null))
                .noneMatch(erreur -> erreur.getTableCible().equals("role") || erreur.getTableCible().equals("type_ressource"));
    }

    @Test
    void ressourceSansEgliseNiTypeEcriteAvecColonnesNullesPuisReimportRefuse() {
        List<FichierSource> lot = List.of(csv("ressource.csv", "id,nom,adresse,localisation,type_id,eglise_id,responsable_id",
                "1,Testecriture Eveche,Ambohimanoro,,,,"));

        ResultatImport resultat = importExecuteur.importer(lot, false);

        assertThat(resultat.ecrit()).isTrue();
        assertThat(compter("""
                SELECT count(*) FROM ressource
                WHERE nom = 'Testecriture Eveche' AND eglise_id IS NULL AND type_id IS NULL AND etat = 1
                """)).isEqualTo(1);

        ResultatImport rejeu = importExecuteur.importer(lot, false);

        assertThat(rejeu.ecrit()).isFalse();
        assertThat(rejeu.controle().erreurs().versEntites(null)).singleElement().satisfies(erreur -> {
            assertThat(erreur.getColonne()).isEqualTo("nom, eglise_id");
            assertThat(erreur.getDescription()).startsWith("Déjà présent en base");
        });
    }

    @Test
    void simulationNEcritRien() {
        ResultatImport resultat = importExecuteur.importer(lotComplet("Testecriture", PHOTO_EGLISE), true);

        assertThat(resultat.controle().erreurs().estVide()).isTrue();
        assertThat(resultat.ecrit()).isFalse();
        assertThat(lignesDeTest()).isZero();
    }
}
