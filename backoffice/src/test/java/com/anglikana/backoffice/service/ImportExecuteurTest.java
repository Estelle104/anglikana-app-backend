package com.anglikana.backoffice.service;

import com.anglikana.backoffice.entity.Clerge;
import com.anglikana.backoffice.entity.Diocese;
import com.anglikana.backoffice.entity.HoraireCulte;
import com.anglikana.backoffice.entity.ImportErreur;
import com.anglikana.backoffice.entity.Role;
import com.anglikana.backoffice.entity.TypeRessource;
import com.anglikana.backoffice.repository.ClergeRepository;
import com.anglikana.backoffice.repository.DioceseRepository;
import com.anglikana.backoffice.repository.DistrictRepository;
import com.anglikana.backoffice.repository.EgliseRepository;
import com.anglikana.backoffice.repository.HoraireCulteRepository;
import com.anglikana.backoffice.repository.ParoisseRepository;
import com.anglikana.backoffice.repository.PhotoRepository;
import com.anglikana.backoffice.repository.ReferencesImportRepository;
import com.anglikana.backoffice.repository.RegionRepository;
import com.anglikana.backoffice.repository.RessourceRepository;
import com.anglikana.backoffice.repository.RoleRepository;
import com.anglikana.backoffice.repository.TypeRessourceRepository;
import com.anglikana.backoffice.repository.VerrouImportRepository;
import com.anglikana.backoffice.service.ImportExecuteur.ResultatControle;
import com.anglikana.backoffice.service.LecteurCsv.FichierSource;
import com.anglikana.backoffice.service.LigneValidee.Cible;

import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.TransactionStatus;
import org.springframework.transaction.support.SimpleTransactionStatus;

import java.nio.charset.StandardCharsets;
import java.time.LocalTime;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Phase « valeurs » et phase « références » de l'import généralisé, table par table, sans écriture.
 * Repositories simulés : la base contient les 6 rôles de V5 et, selon le test, quelques lignes.
 */
class ImportExecuteurTest {

    static final String EN_TETE_ROLE = "id,nom,niveau,description";
    static final String EN_TETE_TYPE = "id,nom";
    static final String EN_TETE_CLERGE = "id,nom,prenom,date_naissance,hierarchie,telephone,email,role_id";
    static final String EN_TETE_DIOCESE = "id,nom,carte_qgis,presentation,coordonnees,responsable_id";
    static final String EN_TETE_REGION = "id,nom,carte_qgis,diocese_id,responsable_id";
    static final String EN_TETE_EGLISE = "id,nom,adresse,localisation,historique,paroisse_id,responsable_id,lien_facebook";
    static final String EN_TETE_RESSOURCE = "id,nom,adresse,localisation,type_id,eglise_id,responsable_id";
    static final String EN_TETE_HORAIRE = "id,jour,libelle,debut,fin,eglise_id";
    static final String EN_TETE_PHOTO = "id,url,description,date_ajout,type_entite,entite_id";

    private RoleRepository roleRepository;
    private TypeRessourceRepository typeRessourceRepository;
    private ClergeRepository clergeRepository;
    private DioceseRepository dioceseRepository;
    private ReferencesImportRepository referencesImportRepository;
    private ImportExecuteur executeur;

    static List<Role> rolesV5() {
        return List.of(
                Role.builder().id(1).nom("Évêque").niveau(1).build(),
                Role.builder().id(2).nom("Archidiacre").niveau(2).build(),
                Role.builder().id(3).nom("Doyen").niveau(3).build(),
                Role.builder().id(4).nom("Presbytère").niveau(4).build(),
                Role.builder().id(5).nom("Katekista").niveau(5).build(),
                Role.builder().id(6).nom("Diacre").niveau(6).build());
    }

    @BeforeEach
    void preparer() {
        roleRepository = mock(RoleRepository.class);
        typeRessourceRepository = mock(TypeRessourceRepository.class);
        clergeRepository = mock(ClergeRepository.class);
        dioceseRepository = mock(DioceseRepository.class);
        referencesImportRepository = mock(ReferencesImportRepository.class);
        when(roleRepository.findAll()).thenReturn(rolesV5());
        when(referencesImportRepository.idsActifs(TableImport.ROLE)).thenReturn(Set.of(1, 2, 3, 4, 5, 6));
        executeur = executeur(roleRepository, typeRessourceRepository, clergeRepository, dioceseRepository,
                referencesImportRepository);
    }

    /** Exécuteur avec les 11 traitements réels ; les repositories non fournis sont vides. */
    static ImportExecuteur executeur(RoleRepository roles, TypeRessourceRepository types, ClergeRepository clerges,
                                     DioceseRepository dioceses, ReferencesImportRepository references) {
        return new ImportExecuteur(List.of(
                new PhotoImportHandler(mock(PhotoRepository.class)),
                new RoleImportHandler(roles),
                new TypeRessourceImportHandler(types),
                new ClergeImportHandler(clerges, roles),
                new DioceseImportHandler(dioceses),
                new RegionImportHandler(mock(RegionRepository.class)),
                new DistrictImportHandler(mock(DistrictRepository.class)),
                new ParoisseImportHandler(mock(ParoisseRepository.class)),
                new EgliseImportHandler(mock(EgliseRepository.class)),
                new RessourceImportHandler(mock(RessourceRepository.class)),
                new HoraireCulteImportHandler(mock(HoraireCulteRepository.class))), references,
                mock(VerrouImportRepository.class), mock(EntityManager.class), new TransactionsSansEffet(), Runnable::run);
    }

    /** Gestionnaire de transactions sans base : le contrôle n'écrit rien. */
    static final class TransactionsSansEffet implements PlatformTransactionManager {

        @Override
        public TransactionStatus getTransaction(TransactionDefinition definition) {
            return new SimpleTransactionStatus();
        }

        @Override
        public void commit(TransactionStatus status) {
        }

        @Override
        public void rollback(TransactionStatus status) {
        }
    }

    private static FichierSource csv(String nom, String enTete, String... lignes) {
        return new FichierSource(nom, (enTete + "\n" + String.join("\n", lignes) + "\n").getBytes(StandardCharsets.UTF_8));
    }

    private ResultatControle controler(FichierSource... fichiers) {
        return executeur.controler(List.of(fichiers));
    }

    /** Erreurs au format « fichier | colonne | description | lignes ». */
    static List<String> erreurs(ResultatControle resultat) {
        return resultat.erreurs().versEntites(null).stream().map(ImportExecuteurTest::format).toList();
    }

    static String format(ImportErreur erreur) {
        return erreur.getNomFichier() + " | " + erreur.getColonne() + " | " + erreur.getDescription() + " | " + erreur.getLignes();
    }

    @SuppressWarnings("unchecked")
    private static <E> List<LigneValidee<E>> lignes(ResultatControle resultat, TableImport table) {
        return (List<LigneValidee<E>>) resultat.lignes().get(table);
    }

    // ------------------------------------------------------------------ Lot valide

    @Test
    void lotValideSansErreurAvecReferencesResoluesDansLeLot() {
        ResultatControle resultat = controler(
                csv("clerge.csv", EN_TETE_CLERGE, "10,Rakoto,Jean,12/05/1980,eveque,034 00 000 01,Jean@Exemple.mg,1"),
                csv("diocese.csv", EN_TETE_DIOCESE, "1,Antananarivo,,,,10"),
                csv("region.csv", EN_TETE_REGION, "5,Afovoany,\"POLYGON((47 -19, 48 -19, 48 -18, 47 -18, 47 -19))\",1,"));

        assertThat(erreurs(resultat)).isEmpty();
        assertThat(resultat.lignesLues()).isEqualTo(3);

        LigneValidee<Clerge> clerge = ImportExecuteurTest.<Clerge>lignes(resultat, TableImport.CLERGE).get(0);
        assertThat(clerge.getEntite().getHierarchie()).isEqualTo("Évêque");
        assertThat(clerge.getEntite().getTelephone()).isEqualTo("+261 34 00 000 01");
        assertThat(clerge.getEntite().getEmail()).isEqualTo("jean@exemple.mg");
        // role.csv absent du lot : role_id désigne un rôle en base.
        assertThat(clerge.cible("role_id")).isEqualTo(Cible.enBase(TableImport.ROLE, 1));

        LigneValidee<?> region = lignes(resultat, TableImport.REGION).get(0);
        assertThat(region.cible("diocese_id").ligne())
                .isSameAs(lignes(resultat, TableImport.DIOCESE).get(0));
        assertThat(region.cible("responsable_id")).isNull();
        LigneValidee<?> diocese = lignes(resultat, TableImport.DIOCESE).get(0);
        assertThat(diocese.cible("responsable_id").ligne()).isSameAs(clerge);
    }

    // ------------------------------------------------------------------ Référentiels

    @Test
    void roleDeMemeNiveauEtMemeNomReutiliseSinonCreeOuRefuse() {
        ResultatControle resultat = controler(csv("role.csv", EN_TETE_ROLE,
                "1,EVEQUE,1,Responsable d'un diocèse",
                "6,Diacre,6,",
                "7,Responsable,7,",
                "3,Curé,3,",
                "8,Doyen,8,"));

        List<LigneValidee<Role>> roles = lignes(resultat, TableImport.ROLE);
        assertThat(roles).extracting(LigneValidee::getIdBaseReutilise).containsExactly(1, 6, null, null, null);
        assertThat(erreurs(resultat)).containsExactly(
                "role.csv | nom | " + RoleImportHandler.NIVEAU_D_UN_AUTRE_ROLE + " | 5",
                "role.csv | niveau | " + RoleImportHandler.NOM_D_UN_AUTRE_NIVEAU + " | 6");
    }

    @Test
    void clergeRattacheAuRoleReutiliseOuNouveauDuLot() {
        ResultatControle resultat = controler(
                csv("role.csv", EN_TETE_ROLE, "1,Évêque,1,", "7,Responsable,7,"),
                csv("clerge.csv", EN_TETE_CLERGE, "1,Rabe,,,Évêque,,,1", "2,Rasoa,,,responsable,,,7", "3,Rado,,,Doyen,,,3"));

        List<LigneValidee<Clerge>> clerges = lignes(resultat, TableImport.CLERGE);
        assertThat(clerges.get(0).cible("role_id")).isEqualTo(Cible.enBase(TableImport.ROLE, 1));
        assertThat(clerges.get(1).cible("role_id").ligne().getIdFichier()).isEqualTo(7);
        assertThat(clerges.get(1).getEntite().getHierarchie()).isEqualTo("Responsable");
        // role.csv est dans le lot : l'id 3 est cherché dans le fichier, pas en base.
        assertThat(erreurs(resultat)).containsExactly(
                "clerge.csv | role_id | Introuvable dans le fichier de la table role (aucune ligne de même id) | 4");
    }

    @Test
    void typeDeRessourceDeMemeNomReutilise() {
        when(typeRessourceRepository.findAll()).thenReturn(List.of(TypeRessource.builder().id(4).nom("Ecole").build()));

        ResultatControle resultat = controler(csv("types.csv", EN_TETE_TYPE, "1,École", "2,Toby", "3,toby"));

        assertThat(ImportExecuteurTest.<TypeRessource>lignes(resultat, TableImport.TYPE_RESSOURCE))
                .extracting(LigneValidee::getIdBaseReutilise).containsExactly(4, null, null);
        assertThat(erreurs(resultat)).containsExactly("types.csv | nom | Doublon dans le fichier | 3-4");
    }

    // ------------------------------------------------------------------ Valeurs et identifiants

    @Test
    void reglesDeValeurDuClergeReprisesDeLImportDuClergeSeul() {
        ResultatControle resultat = controler(csv("clerge.csv", EN_TETE_CLERGE,
                "1,,,31/02/1980,Doyen,034 12 345 6,a@b,3",
                "2,Rabe,,01/01/2999,Diacre,,,0",
                "3,Rabe,Paul,,Évêque,,,3",
                "4,Rabe,Paul,,,,,x",
                "5,Trop,de,champs"));

        // Tri : première ligne concernée, puis colonne ; une même erreur sur plusieurs lignes n'en fait qu'une.
        assertThat(erreurs(resultat)).containsExactly(
                "clerge.csv | date_naissance | Date invalide (format attendu : jj/mm/aaaa) | 2",
                "clerge.csv | email | Format invalide (attendu : nom@domaine.tld) | 2",
                "clerge.csv | nom | Valeur obligatoire | 2",
                "clerge.csv | telephone | Format invalide (attendu : mobile malgache, 03X XX XXX XX ou +261 3X XX XXX XX) | 2",
                "clerge.csv | date_naissance | Date dans le futur | 3",
                "clerge.csv | role_id | " + ControleLigne.ENTIER_POSITIF + " | 3,5",
                "clerge.csv | hierarchie | " + ClergeImportHandler.HIERARCHIE_DIFFERENTE + " | 4",
                "clerge.csv | nom, prenom | Doublon dans le fichier | 4-5",
                "clerge.csv | hierarchie | Valeur obligatoire | 5",
                "clerge.csv | null | Nombre de champs différent de celui de l'en-tête (8 colonnes) | 6");
    }

    @Test
    void doublonDuClergeAvecUnMembreActifEnBase() {
        when(clergeRepository.findAll()).thenReturn(List.of(Clerge.builder().nom("RABE").prenom("Paul")
                .telephone("034 12 345 67").build()));

        ResultatControle resultat = controler(csv("clerge.csv", EN_TETE_CLERGE,
                "1,Rabé,paul,,Doyen,,,3", "2,Autre,,,Doyen,+261 34 12 345 67,,3"));

        assertThat(erreurs(resultat)).containsExactly(
                "clerge.csv | nom, prenom | " + ImportTableHandler.DOUBLON_BASE + " | 2",
                "clerge.csv | telephone | " + ImportTableHandler.DOUBLON_BASE + " | 3");
    }

    @Test
    void idObligatoireUniqueSaufPourLesTablesFeuilles() {
        ResultatControle resultat = controler(
                csv("diocese.csv", EN_TETE_DIOCESE, ",Sans id,,,,", "2,A,,,,", "2,B,,,,"),
                csv("ressource.csv", EN_TETE_RESSOURCE, ",École,,,1,1,", ",Toby,,,1,1,"));

        assertThat(erreurs(resultat)).contains(
                "diocese.csv | id | Valeur obligatoire | 2",
                "diocese.csv | id | " + ImportTableHandler.ID_EN_DOUBLE + " | 3-4");
        assertThat(erreurs(resultat)).noneMatch(erreur -> erreur.startsWith("ressource.csv | id"));
    }

    // ------------------------------------------------------------------ Références

    @Test
    void referenceVersUneTableAbsenteDuLotChercheeEnBase() {
        when(referencesImportRepository.idsActifs(TableImport.DIOCESE)).thenReturn(Set.of(1));

        ResultatControle resultat = controler(csv("region.csv", EN_TETE_REGION, "1,Nord,,1,", "2,Sud,,9,", "3,Est,,,"));

        assertThat(lignes(resultat, TableImport.REGION).get(0).cible("diocese_id"))
                .isEqualTo(Cible.enBase(TableImport.DIOCESE, 1));
        assertThat(erreurs(resultat)).containsExactly(
                "region.csv | diocese_id | Introuvable en base parmi les lignes actives de la table diocese "
                        + "(fichier de cette table absent de l'import) | 3",
                "region.csv | diocese_id | Valeur obligatoire | 4");
    }

    @Test
    void referenceVersUnFichierIllisibleNonVerifiable() {
        StringBuilder diocesesTropLong = new StringBuilder(EN_TETE_DIOCESE + "\n");
        for (int i = 1; i <= LecteurCsv.MAX_LIGNES + 1; i++) {
            diocesesTropLong.append(i).append(",D").append(i).append(",,,,\n");
        }

        ResultatControle resultat = controler(
                new FichierSource("diocese.csv", diocesesTropLong.toString().getBytes(StandardCharsets.UTF_8)),
                csv("region.csv", EN_TETE_REGION, "1,Nord,,1,"));

        assertThat(erreurs(resultat)).singleElement().asString().startsWith("diocese.csv | null | Fichier trop long");
        assertThat(lignes(resultat, TableImport.REGION).get(0).cible("diocese_id"))
                .isEqualTo(Cible.nonVerifiable(TableImport.DIOCESE));
    }

    @Test
    void doublonDeNomSousLeMemeParentDansLeFichierEtEnBase() {
        when(dioceseRepository.findAll()).thenReturn(List.of(Diocese.builder().id(3).nom("Toamasina").build()));

        ResultatControle resultat = controler(
                csv("diocese.csv", EN_TETE_DIOCESE, "1,TOAMASINA,,,,", "2,Antananarivo,,,,"),
                csv("region.csv", EN_TETE_REGION, "1,Nord,,2,", "2,nord,,2,", "3,Nord,,1,"));

        assertThat(erreurs(resultat)).containsExactly(
                "diocese.csv | nom | " + ImportTableHandler.DOUBLON_BASE + " | 2",
                "region.csv | nom, diocese_id | Doublon dans le fichier | 2-3");
    }

    @Test
    void ressourceSansEgliseNiTypeAccepteeEtDoublonParmiLesRessourcesSansEglise() {
        when(referencesImportRepository.idsActifs(TableImport.EGLISE)).thenReturn(Set.of(1));
        when(referencesImportRepository.idsActifs(TableImport.TYPE_RESSOURCE)).thenReturn(Set.of(1));

        ResultatControle resultat = controler(csv("ressource.csv", EN_TETE_RESSOURCE,
                "1,Évêché,Ambohimanoro,,,,",
                "2,EVECHE,,,1,,",
                "3,Évêché,,,,1,",
                "4,Institut,,,9,,",
                "5,Musée,,,,8,"));

        assertThat(lignes(resultat, TableImport.RESSOURCE).get(0).cible("eglise_id")).isNull();
        assertThat(lignes(resultat, TableImport.RESSOURCE).get(0).cible("type_id")).isNull();
        // Même nom sans église : doublon ; même nom dans une église : distinct.
        assertThat(erreurs(resultat)).containsExactly(
                "ressource.csv | nom, eglise_id | Doublon dans le fichier | 2-3",
                "ressource.csv | type_id | Introuvable en base parmi les lignes actives de la table type_ressource "
                        + "(fichier de cette table absent de l'import) | 5",
                "ressource.csv | eglise_id | Introuvable en base parmi les lignes actives de la table eglise "
                        + "(fichier de cette table absent de l'import) | 6");
    }

    // ------------------------------------------------------------------ Géographie, horaires, photos

    @Test
    void localisationEtLienDUneEglise() {
        when(referencesImportRepository.idsActifs(TableImport.PAROISSE)).thenReturn(Set.of(1));

        ResultatControle resultat = controler(csv("eglise.csv", EN_TETE_EGLISE,
                "1,Santa Petera,,POINT(47.537521 -18.919169),,1,,https://web.facebook.com/eem",
                "2,Santa Jaona,,47.5 -18.9,,1,,facebook",
                "3,Santa Maria,,POINT(-18.9 147.5),,1,,"));

        assertThat(erreurs(resultat)).containsExactly(
                "eglise.csv | lien_facebook | Adresse invalide (attendu : http:// ou https:// suivi d'un nom de domaine) | 3",
                "eglise.csv | localisation | La localisation doit être un POINT(longitude latitude) au format WKT | 3",
                "eglise.csv | localisation | Coordonnées hors WGS 84 : exportez la couche QGIS en EPSG:4326 (longitude, latitude) | 4");
    }

    @Test
    void horairesJourCanoniqueEtFinApresDebut() {
        when(referencesImportRepository.idsActifs(TableImport.EGLISE)).thenReturn(Set.of(50));

        ResultatControle resultat = controler(csv("horaire_culte.csv", EN_TETE_HORAIRE,
                ",dimanche ,Culte,08:45:00,11:00:00,50",
                ",Dominika,Culte,08:45,11:00,50",
                ",Dimanche,Culte,10:00,09:00,50",
                ",DIMANCHE,Autre,08:45,,50"));

        HoraireCulte horaire = ImportExecuteurTest.<HoraireCulte>lignes(resultat, TableImport.HORAIRE_CULTE).get(0).getEntite();
        assertThat(horaire.getJour()).isEqualTo("Dimanche");
        assertThat(horaire.getDebut()).isEqualTo(LocalTime.of(8, 45));
        assertThat(erreurs(resultat)).containsExactly(
                "horaire_culte.csv | eglise_id, jour, debut | Doublon dans le fichier | 2,5",
                "horaire_culte.csv | jour | Valeur non acceptée (attendu : Lundi, Mardi, Mercredi, Jeudi, Vendredi, Samedi, Dimanche) | 3",
                "horaire_culte.csv | fin | " + HoraireCulteImportHandler.FIN_AVANT_DEBUT + " | 4");
    }

    @Test
    void photoViseUneLigneDeLaTableDeSonType() {
        when(referencesImportRepository.idsActifs(TableImport.CLERGE)).thenReturn(Set.of(1));

        ResultatControle resultat = controler(
                csv("eglise.csv", EN_TETE_EGLISE, "1,Santa Petera,,,,1,,"),
                csv("ressource.csv", EN_TETE_RESSOURCE, ",École,,,1,1,"),
                csv("photos.csv", EN_TETE_PHOTO,
                        "1,https://example.com/a.jpg,,2026-11-16,eglise,1",
                        "2,https://example.com/b.jpg,,2026-11-16,clerge,1",
                        "3,https://example.com/c.jpg,,2026-11-16,ressource,1",
                        "4,https://example.com/d.jpg,,16/11/2026,paroisse,1"));

        assertThat(erreurs(resultat)).filteredOn(erreur -> erreur.startsWith("photos.csv")).containsExactly(
                "photos.csv | entite_id | Introuvable dans le fichier de la table ressource (aucune ligne de même id) | 4",
                "photos.csv | date_ajout | Date invalide (format attendu : aaaa-mm-jj) | 5",
                "photos.csv | type_entite | Valeur non acceptée (attendu : eglise, ressource, clerge) | 5");
        assertThat(lignes(resultat, TableImport.PHOTO).get(1).cible("entite_id"))
                .isEqualTo(Cible.enBase(TableImport.CLERGE, 1));
    }
}
