package com.anglikana.backoffice.service;

import com.anglikana.backoffice.dto.ImportErreurDTO;
import com.anglikana.backoffice.dto.ImportRapportDTO;
import com.anglikana.backoffice.entity.Clerge;
import com.anglikana.backoffice.entity.Role;
import com.anglikana.backoffice.repository.ClergeRepository;
import com.anglikana.backoffice.repository.RoleRepository;
import com.anglikana.backoffice.repository.VerrouImportRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.mock.web.MockMultipartFile;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.TreeSet;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** Import CSV du clergé : lecture du fichier, règles de chaque colonne, doublons, tout ou rien. */
class ClergeImportServiceTest {

    private static final String EN_TETE = "id,nom,prenom,date_naissance,hierarchie,telephone,email,role_id";

    private ClergeRepository clergeRepository;
    private VerrouImportRepository verrouImportRepository;
    private ClergeImportService service;

    @BeforeEach
    void preparer() {
        clergeRepository = mock(ClergeRepository.class);
        RoleRepository roleRepository = mock(RoleRepository.class);
        verrouImportRepository = mock(VerrouImportRepository.class);
        when(roleRepository.findAll()).thenReturn(List.of(
                role(1, "Évêque", 1), role(2, "Archidiacre", 2), role(3, "Doyen", 3),
                role(4, "Presbytère", 4), role(5, "Katekista", 5), role(6, "Diacre", 6)));
        when(clergeRepository.findAll()).thenReturn(List.of());
        service = new ClergeImportService(clergeRepository, roleRepository, verrouImportRepository);
    }

    private static Role role(int id, String nom, int niveau) {
        return Role.builder().id(id).nom(nom).niveau(niveau).build();
    }

    private static MockMultipartFile fichier(String nom, byte[] contenu) {
        return new MockMultipartFile("fichier", nom, "text/csv", contenu);
    }

    /** Fichier .csv : l'en-tête attendu suivi des lignes données. */
    private static MockMultipartFile csv(String... lignes) {
        return fichier("clerge.csv", (EN_TETE + "\n" + String.join("\n", lignes)).getBytes(StandardCharsets.UTF_8));
    }

    private ImportRapportDTO importer(MockMultipartFile fichier) {
        return service.importer(fichier, false);
    }

    private static ImportErreurDTO erreur(ImportRapportDTO rapport, String colonne, String debutRegle) {
        return rapport.getErreurs().stream()
                .filter(erreur -> java.util.Objects.equals(erreur.getColonne(), colonne)
                        && erreur.getRegle().startsWith(debutRegle))
                .findFirst()
                .orElseThrow(() -> new AssertionError("Erreur absente : " + colonne + " / " + debutRegle
                        + " parmi " + rapport.getErreurs().stream().map(e -> e.getColonne() + " / " + e.getRegle()).toList()));
    }

    @SuppressWarnings("unchecked")
    private List<Clerge> clergesEnregistres() {
        ArgumentCaptor<List<Clerge>> captor = ArgumentCaptor.forClass(List.class);
        verify(clergeRepository).saveAll(captor.capture());
        return captor.getValue();
    }

    private void verifierRienNEstEcrit() {
        verify(clergeRepository, never()).saveAll(anyList());
    }

    // ------------------------------------------------------------------ Fichier valide

    @Test
    void chaqueLigneValideCreeUnMembreNormalise() {
        ImportRapportDTO rapport = importer(csv(
                "41, Rabe ,Jean   Paul,12/05/1980,Doyen ,034 12 345 67, Jean.Rabe@Exemple.MG ,3",
                "42,Rakoto,,,diacre,+261 33 98 765 43,,6",
                "43,Randria,Marie,,Évêque,,\"marie.randria@exemple.mg\",1"));

        assertThat(rapport.getNombreErreurs()).isZero();
        assertThat(rapport.getLignesLues()).isEqualTo(3);
        assertThat(rapport.getLignesCreees()).isEqualTo(3);
        assertThat(rapport.isSimulation()).isFalse();

        List<Clerge> clerges = clergesEnregistres();
        assertThat(clerges).hasSize(3);
        Clerge premier = clerges.get(0);
        assertThat(premier.getId()).isNull();
        assertThat(premier.getNom()).isEqualTo("Rabe");
        assertThat(premier.getPrenom()).isEqualTo("Jean Paul");
        assertThat(premier.getDateNaissance()).isEqualTo(LocalDate.of(1980, 5, 12));
        assertThat(premier.getHierarchie()).isEqualTo("Doyen");
        assertThat(premier.getTelephone()).isEqualTo("+261 34 12 345 67");
        assertThat(premier.getEmail()).isEqualTo("jean.rabe@exemple.mg");
        assertThat(premier.getRole().getId()).isEqualTo(3);
        assertThat(premier.getEtat()).isEqualTo((short) 1);

        Clerge deuxieme = clerges.get(1);
        assertThat(deuxieme.getPrenom()).isNull();
        assertThat(deuxieme.getEmail()).isNull();
        assertThat(deuxieme.getHierarchie()).isEqualTo("Diacre");
        assertThat(deuxieme.getTelephone()).isEqualTo("+261 33 98 765 43");
        assertThat(deuxieme.getRole().getNiveau()).isEqualTo(6);

        verify(verrouImportRepository).verrouiller(VerrouImportRepository.CLE_IMPORT_CLERGE);
    }

    @Test
    void lesColonnesPeuventEtreDansUnAutreOrdre() {
        MockMultipartFile fichier = fichier("clerge.csv",
                ("role_id,email,telephone,hierarchie,date_naissance,prenom,nom,id\n3,,,Doyen,,Jean,Rabe,1")
                        .getBytes(StandardCharsets.UTF_8));

        ImportRapportDTO rapport = importer(fichier);

        assertThat(rapport.getLignesCreees()).isEqualTo(1);
        assertThat(clergesEnregistres().get(0).getNom()).isEqualTo("Rabe");
    }

    @Test
    void unFichierAvecBomEtLignesVidesEstAccepte() {
        byte[] contenu = ("﻿" + EN_TETE + "\r\n1,Rabe,Jean,,Doyen,,,3\r\n\r\n2,Rakoto,Paul,,Diacre,,,6\r\n\r\n")
                .getBytes(StandardCharsets.UTF_8);

        ImportRapportDTO rapport = importer(fichier("CLERGE.CSV", contenu));

        assertThat(rapport.getNombreErreurs()).isZero();
        assertThat(rapport.getLignesLues()).isEqualTo(2);
        assertThat(rapport.getLignesCreees()).isEqualTo(2);
    }

    @Test
    void uneValeurEntreGuillemetsPeutContenirUneVirgule() {
        ImportRapportDTO rapport = importer(csv("1,\"Rabe, dit Ra\",Jean,,Doyen,,,3"));

        assertThat(rapport.getNombreErreurs()).isZero();
        assertThat(clergesEnregistres().get(0).getNom()).isEqualTo("Rabe, dit Ra");
    }

    @Test
    void laSimulationNEcritRien() {
        ImportRapportDTO rapport = service.importer(csv("1,Rabe,Jean,,Doyen,,,3"), true);

        assertThat(rapport.isSimulation()).isTrue();
        assertThat(rapport.getNombreErreurs()).isZero();
        assertThat(rapport.getLignesLues()).isEqualTo(1);
        assertThat(rapport.getLignesCreees()).isZero();
        verifierRienNEstEcrit();
        verify(verrouImportRepository, never()).verrouiller(anyLong());
    }

    // ------------------------------------------------------------------ Tout ou rien et regroupement

    @Test
    void uneSeuleLigneFautiveEmpecheToutEcritureEtLesErreursSontRegroupees() {
        ImportRapportDTO rapport = importer(csv(
                "1,Rabe,Jean,,Doyen,,rabe@exemple,com,3",
                "2,Rakoto,Paul,,Doyen,,rakoto@exemple,3",
                "3,Randria,Marie,,Doyen,,randria@,3",
                "4,Razafy,Lalao,,Doyen,,razafy@exemple.mg,3",
                "5,Rasoa,Hery,,Doyen,,rasoa,3",
                "6,Ravelo,Michel,,Doyen,08 54 110 33,,3"));

        assertThat(rapport.getLignesLues()).isEqualTo(6);
        assertThat(rapport.getLignesCreees()).isZero();
        verifierRienNEstEcrit();
        verify(verrouImportRepository, never()).verrouiller(anyLong());

        // Ligne 2 : 9 champs au lieu de 8 (virgule non protégée par des guillemets).
        assertThat(erreur(rapport, null, "Nombre de champs").getLignes()).isEqualTo("2");
        ImportErreurDTO email = erreur(rapport, "email", "Format invalide");
        assertThat(email.getLignes()).isEqualTo("3-4,6");
        assertThat(email.getOccurrences()).isEqualTo(3);
        assertThat(erreur(rapport, "telephone", "Format invalide").getLignes()).isEqualTo("7");
        assertThat(rapport.getNombreErreurs()).isEqualTo(5);
    }

    @Test
    void lesMessagesNeReprennentJamaisLaValeurFautive() {
        ImportRapportDTO rapport = importer(csv("1,Rabe,Jean,,Doyen,08 54 110 33,secret@exemple,3"));

        assertThat(rapport.getErreurs()).isNotEmpty().allSatisfy(erreur -> {
            assertThat(erreur.getRegle()).doesNotContain("08 54 110 33").doesNotContain("secret");
        });
    }

    // ------------------------------------------------------------------ Règles par colonne

    @Test
    void roleIdObligatoireEntierEtExistant() {
        ImportRapportDTO rapport = importer(csv(
                "1,Rabe,Jean,,Doyen,,,",
                "2,Rakoto,Paul,,Doyen,,,trois",
                "3,Randria,Marie,,Doyen,,,9",
                "4,Razafy,Lalao,,Diacre,,,0"));

        assertThat(erreur(rapport, "role_id", ClergeImportService.REGLE_OBLIGATOIRE).getLignes()).isEqualTo("2");
        assertThat(erreur(rapport, "role_id", "Doit être un nombre entier").getLignes()).isEqualTo("3");
        ImportErreurDTO inconnu = erreur(rapport, "role_id", "Rôle inconnu");
        assertThat(inconnu.getLignes()).isEqualTo("4-5");
        assertThat(inconnu.getRegle()).contains("1, 2, 3, 4, 5, 6");
        verifierRienNEstEcrit();
    }

    @Test
    void hierarchieObligatoireEtEgaleAuNomDuRole() {
        ImportRapportDTO rapport = importer(csv(
                "1,Rabe,Jean,,Doyen,,,4",
                "2,Rakoto,Paul,,,,,3",
                "3,Randria,Marie,,EVEQUE,,,1"));

        assertThat(erreur(rapport, "hierarchie", "Ne correspond pas").getLignes()).isEqualTo("2");
        assertThat(erreur(rapport, "hierarchie", ClergeImportService.REGLE_OBLIGATOIRE).getLignes()).isEqualTo("3");
        assertThat(rapport.getNombreErreurs()).isEqualTo(2);
    }

    @Test
    void nomObligatoireEtLimiteA100Caracteres() {
        ImportRapportDTO rapport = importer(csv(
                "1,  ,Jean,,Doyen,,,3",
                "2," + "R".repeat(101) + ",Paul,,Doyen,,,3",
                "3,Randria," + "M".repeat(101) + ",,Doyen,,,3"));

        assertThat(erreur(rapport, "nom", ClergeImportService.REGLE_OBLIGATOIRE).getLignes()).isEqualTo("2");
        assertThat(erreur(rapport, "nom", "100 caractères").getLignes()).isEqualTo("3");
        assertThat(erreur(rapport, "prenom", "100 caractères").getLignes()).isEqualTo("4");
    }

    @Test
    void dateDeNaissanceAuFormatJourMoisAnneeEtPasDansLeFutur() {
        ImportRapportDTO rapport = importer(csv(
                "1,Rabe,Jean,1980-05-12,Doyen,,,3",
                "2,Rakoto,Paul,31/02/1980,Doyen,,,3",
                "3,Randria,Marie,01/01/2999,Doyen,,,3",
                "4,Razafy,Lalao,29/02/2000,Doyen,,,3"));

        assertThat(erreur(rapport, "date_naissance", "Date invalide").getLignes()).isEqualTo("2-3");
        assertThat(erreur(rapport, "date_naissance", "Date dans le futur").getLignes()).isEqualTo("4");
        assertThat(rapport.getNombreErreurs()).isEqualTo(3);
    }

    @Test
    void emailLimiteA150Caracteres() {
        ImportRapportDTO rapport = importer(csv("1,Rabe,Jean,,Doyen,," + "a".repeat(140) + "@exemple.mg,3"));

        assertThat(erreur(rapport, "email", "150 caractères").getLignes()).isEqualTo("2");
    }

    @Test
    void telephoneMobileMalgacheNormalise() {
        assertThat(ClergeImportService.normaliserTelephone("034 12 345 67")).isEqualTo("+261 34 12 345 67");
        assertThat(ClergeImportService.normaliserTelephone("0321234567")).isEqualTo("+261 32 12 345 67");
        assertThat(ClergeImportService.normaliserTelephone("+261 38 12 345 67")).isEqualTo("+261 38 12 345 67");
        assertThat(ClergeImportService.normaliserTelephone("+261391234567")).isEqualTo("+261 39 12 345 67");
        assertThat(ClergeImportService.normaliserTelephone("08 54 110 33")).isNull();
        assertThat(ClergeImportService.normaliserTelephone("031 12 345 67")).isNull();
        assertThat(ClergeImportService.normaliserTelephone("034 12 345 6")).isNull();
        assertThat(ClergeImportService.normaliserTelephone("034.12.345.67")).isNull();
    }

    @Test
    void comparaisonSansAccentsNiCasseNiEspacesSuperflus() {
        assertThat(ClergeImportService.cleComparaison("  Évêque  ")).isEqualTo("eveque");
        assertThat(ClergeImportService.cleComparaison("Jean   PAUL")).isEqualTo("jean paul");
        assertThat(ClergeImportService.cleComparaison(null)).isEmpty();
        assertThat(ClergeImportService.normaliserTexte("   ")).isNull();
        assertThat(ClergeImportService.chiffresTelephone("034 12 345 67")).isEqualTo("261341234567");
        assertThat(ClergeImportService.chiffresTelephone("+261 34 12 345 67")).isEqualTo("261341234567");
    }

    // ------------------------------------------------------------------ Doublons

    @Test
    void doublonsDansLeFichierSignalesSurChaqueLigne() {
        ImportRapportDTO rapport = importer(csv(
                "1,Rabé,Jean,,Doyen,034 12 345 67,,3",
                "2,RABE, jean ,,Doyen,,,3",
                "3,Rakoto,Paul,,Doyen,+261341234567,,3",
                "4,Randria,Marie,,Doyen,,marie@exemple.mg,3",
                "5,Razafy,Lalao,,Doyen,,MARIE@exemple.mg,3"));

        assertThat(erreur(rapport, ClergeImportService.COLONNES_NOM_PRENOM, ClergeImportService.REGLE_DOUBLON_FICHIER)
                .getLignes()).isEqualTo("2-3");
        assertThat(erreur(rapport, "telephone", ClergeImportService.REGLE_DOUBLON_FICHIER).getLignes()).isEqualTo("2,4");
        assertThat(erreur(rapport, "email", ClergeImportService.REGLE_DOUBLON_FICHIER).getLignes()).isEqualTo("5-6");
        verifierRienNEstEcrit();
    }

    @Test
    void uneLigneDejaPresenteEnBaseEstRefuseeSansMiseAJour() {
        when(clergeRepository.findAll()).thenReturn(List.of(Clerge.builder().id(8).nom("Rabe").prenom("Jean")
                .telephone("+261 34 99 999 99").email("present@exemple.mg").build()));

        ImportRapportDTO rapport = importer(csv(
                "1,rabe,JEAN,,Doyen,,,3",
                "2,Rakoto,Paul,,Doyen,0349999999,,3",
                "3,Randria,Marie,,Doyen,,Present@Exemple.mg,3",
                "4,Razafy,Lalao,,Doyen,,,3"));

        assertThat(erreur(rapport, ClergeImportService.COLONNES_NOM_PRENOM, ClergeImportService.REGLE_DOUBLON_BASE)
                .getLignes()).isEqualTo("2");
        assertThat(erreur(rapport, "telephone", ClergeImportService.REGLE_DOUBLON_BASE).getLignes()).isEqualTo("3");
        assertThat(erreur(rapport, "email", ClergeImportService.REGLE_DOUBLON_BASE).getLignes()).isEqualTo("4");
        assertThat(rapport.getNombreErreurs()).isEqualTo(3);
        assertThat(rapport.getLignesCreees()).isZero();
        // Le contrôle contre la base se fait sous verrou, car l'écriture était possible.
        verify(verrouImportRepository).verrouiller(VerrouImportRepository.CLE_IMPORT_CLERGE);
        verifierRienNEstEcrit();
    }

    // ------------------------------------------------------------------ Fichier refusé en entier

    private static void refuse(Runnable appel, int statut, String debutMessage) {
        assertThatThrownBy(appel::run)
                .isInstanceOf(ImportCsvException.class)
                .hasMessageStartingWith(debutMessage)
                .satisfies(e -> assertThat(((ImportCsvException) e).getStatut()).isEqualTo(statut));
    }

    @Test
    void enTeteAvecColonneManquanteInconnueOuRepetee() {
        refuse(() -> importer(fichier("c.csv", "id,nom,prenom,date_naissance,hierarchie,telephone,email\n1,Rabe,,,,,"
                .getBytes(StandardCharsets.UTF_8))), 400, "En-tête non conforme : colonne(s) manquante(s) : role_id");
        refuse(() -> importer(fichier("c.csv", (EN_TETE + ",adresse\n").getBytes(StandardCharsets.UTF_8))),
                400, "En-tête non conforme : colonne(s) inconnue(s) : adresse");
        refuse(() -> importer(fichier("c.csv", (EN_TETE + ",nom\n").getBytes(StandardCharsets.UTF_8))),
                400, "En-tête non conforme : colonne(s) répétée(s) : nom");
        verifierRienNEstEcrit();
    }

    @Test
    void fichierAbsentVideSansEnTeteOuMalNomme() {
        refuse(() -> service.importer(null, false), 400, "Fichier absent ou vide");
        refuse(() -> importer(fichier("c.csv", new byte[0])), 400, "Fichier absent ou vide");
        refuse(() -> importer(fichier("c.csv", "\n\n".getBytes(StandardCharsets.UTF_8))), 400, "En-tête absent");
        refuse(() -> importer(fichier("c.txt", EN_TETE.getBytes(StandardCharsets.UTF_8))), 400, "Extension non acceptée");
        refuse(() -> importer(fichier(null, EN_TETE.getBytes(StandardCharsets.UTF_8))), 400, "Extension non acceptée");
    }

    @Test
    void encodageAutreQueUtf8Refuse() {
        byte[] windows1252 = (EN_TETE + "\n1,Rabe,Jean,,Évêque,,,1").getBytes(java.nio.charset.Charset.forName("windows-1252"));

        refuse(() -> importer(fichier("c.csv", windows1252)), 400, "Encodage non accepté");
    }

    @Test
    void guillemetsNonFermesRefuses() {
        refuse(() -> importer(csv("1,\"Rabe,Jean,,Doyen,,,3")), 400, "Fichier CSV mal formé");
    }

    @Test
    void fichierDePlusDUnMegaOctetRefuseEn413() {
        byte[] contenu = new byte[(int) LecteurCsv.TAILLE_MAX_OCTETS + 1];
        java.util.Arrays.fill(contenu, (byte) 'a');

        refuse(() -> importer(fichier("c.csv", contenu)), 413, "Fichier trop volumineux");
    }

    @Test
    void auPlusDixMilleLignesDeDonnees() {
        List<String> lignes = new ArrayList<>();
        for (int i = 0; i <= LecteurCsv.MAX_LIGNES; i++) {
            lignes.add(i + ",Nom" + i + ",,,Doyen,,,3");
        }

        refuse(() -> importer(csv(lignes.toArray(String[]::new))), 400, "Fichier trop long");
    }

    // ------------------------------------------------------------------ Regroupement des lignes

    @Test
    void numerosDeLigneEcritsEnPlages() {
        assertThat(CollecteurErreursImport.enPlages(new TreeSet<>(List.of(2, 3, 4, 9)))).isEqualTo("2-4,9");
        assertThat(CollecteurErreursImport.enPlages(new TreeSet<>(List.of(5)))).isEqualTo("5");
        assertThat(CollecteurErreursImport.enPlages(new TreeSet<>(List.of(2, 4, 5, 7, 8, 9)))).isEqualTo("2,4-5,7-9");
    }

    @Test
    void leRapportDetailleAuPlusCentGroupesMaisCompteToutesLesErreurs() {
        CollecteurErreursImport collecteur = new CollecteurErreursImport();
        for (int i = 0; i < 150; i++) {
            collecteur.ajouter("colonne" + i, "Règle", i + 2);
        }
        collecteur.ajouter("colonne0", "Règle", 2);

        assertThat(collecteur.getTotal()).isEqualTo(150);
        assertThat(collecteur.versDTO()).hasSize(CollecteurErreursImport.MAX_GROUPES);
    }
}
