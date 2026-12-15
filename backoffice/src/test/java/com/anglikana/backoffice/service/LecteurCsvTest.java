package com.anglikana.backoffice.service;

import com.anglikana.backoffice.entity.ImportErreur;
import com.anglikana.backoffice.service.LecteurCsv.FichierLu;
import com.anglikana.backoffice.service.LecteurCsv.FichierSource;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/** Lecture d'un lot de fichiers de l'import généralisé : erreurs de fichier, détection, ordre. */
class LecteurCsvTest {

    private CollecteurErreursImport erreurs;

    @BeforeEach
    void preparer() {
        erreurs = new CollecteurErreursImport();
    }

    private static FichierSource csv(String nom, String contenu) {
        return new FichierSource(nom, contenu.getBytes(StandardCharsets.UTF_8));
    }

    private List<FichierLu> lire(FichierSource... fichiers) {
        return LecteurCsv.lireLot(List.of(fichiers), erreurs);
    }

    /** Erreurs consignées, au format « fichier | description ». */
    private List<String> erreursDeFichier() {
        return erreurs.versEntites(null).stream()
                .map(erreur -> erreur.getNomFichier() + " | " + erreur.getDescription())
                .toList();
    }

    @Test
    void tableDetecteeParLEnTeteEtLignesLues() {
        List<FichierLu> lus = lire(csv("ACA data v1 - diocèse.csv",
                "id,nom,carte_qgis,presentation,coordonnees,responsable_id\r\n1,DIOSESY ,,,,1\r\n"));

        assertThat(erreurs.estVide()).isTrue();
        FichierLu lu = lus.get(0);
        assertThat(lu.valide()).isTrue();
        assertThat(lu.table()).isEqualTo(TableImport.DIOCESE);
        assertThat(lu.lignes()).hasSize(1);
        assertThat(lu.lignes().get(0).getNumero()).isEqualTo(2);
        assertThat(lu.lignes().get(0).valeur("nom")).isEqualTo("DIOSESY ");
    }

    @Test
    void enTeteEnMajusculesAvecEspacesEtBomAccepte() {
        List<FichierLu> lus = lire(new FichierSource("types.csv",
                "﻿ ID , Nom \n1,École\n".getBytes(StandardCharsets.UTF_8)));

        assertThat(erreurs.estVide()).isTrue();
        assertThat(lus.get(0).table()).isEqualTo(TableImport.TYPE_RESSOURCE);
        assertThat(lus.get(0).lignes().get(0).valeur("nom")).isEqualTo("École");
    }

    @Test
    void fichiersTriesDansLOrdreDeTraitement() {
        List<FichierLu> lus = lire(
                csv("eglise.csv", "id,nom,adresse,localisation,historique,paroisse_id,responsable_id,lien_facebook\n"),
                csv("inconnu.csv", "a,b\n"),
                csv("role.csv", "id,nom,niveau,description\n"),
                csv("clerge.csv", "id,nom,prenom,date_naissance,hierarchie,telephone,email,role_id\n"));

        assertThat(lus).extracting(FichierLu::nom)
                .containsExactly("role.csv", "clerge.csv", "eglise.csv", "inconnu.csv");
    }

    @Test
    void erreursDeFichierConsigneesSansBloquerLesAutres() {
        byte[] latin1 = "id,nom\n1,École\n".getBytes(StandardCharsets.ISO_8859_1);
        List<FichierLu> lus = lire(
                csv("notes.txt", "id,nom\n"),
                new FichierSource("vide.csv", new byte[0]),
                new FichierSource("latin1.csv", latin1),
                csv("guillemets.csv", "id,nom\n1,\"École\n"),
                csv("blanc.csv", "\n\n"),
                csv("role.csv", "id,nom,niveau,description\n1,Évêque,1,\n"));

        assertThat(erreursDeFichier()).containsExactlyInAnyOrder(
                "notes.txt | Extension non acceptée : le fichier doit être un .csv",
                "vide.csv | Fichier vide",
                "latin1.csv | Encodage non accepté : le fichier doit être enregistré en UTF-8",
                "guillemets.csv | Fichier CSV mal formé : une valeur entre guillemets n'est pas fermée",
                "blanc.csv | En-tête absent : la première ligne doit contenir les noms des colonnes");
        assertThat(lus).filteredOn(FichierLu::valide).extracting(FichierLu::nom).containsExactly("role.csv");
        assertThat(lus).filteredOn(fichier -> !fichier.valide())
                .allSatisfy(fichier -> assertThat(fichier.lignes()).isEmpty());
    }

    @Test
    void fichierTropVolumineux() {
        byte[] gros = new byte[(int) LecteurCsv.TAILLE_MAX_OCTETS + 1];
        lire(new FichierSource("gros.csv", gros));

        assertThat(erreursDeFichier()).containsExactly("gros.csv | Fichier trop volumineux : 1 Mo au maximum");
    }

    @Test
    void fichierTropLong() {
        StringBuilder contenu = new StringBuilder("id,nom\n");
        for (int i = 0; i <= LecteurCsv.MAX_LIGNES; i++) {
            contenu.append(i).append(",Type\n");
        }
        List<FichierLu> lus = lire(csv("types.csv", contenu.toString()));

        assertThat(lus.get(0).valide()).isFalse();
        assertThat(lus.get(0).table()).isEqualTo(TableImport.TYPE_RESSOURCE);
        assertThat(erreurs.versEntites(null).get(0).getTableCible()).isEqualTo("type_ressource");
    }

    @Test
    void enTeteNonReconnuIndiqueLaTableLaPlusProche() {
        lire(csv("eglises.csv", "id,nom,adresse,localisation,historique,paroisse_id,responsable,lien_facebook\n"));

        assertThat(erreursDeFichier()).containsExactly("eglises.csv | En-tête non reconnu : ses colonnes ne "
                + "correspondent à aucune table. Table la plus proche : eglise ; colonne(s) manquante(s) : "
                + "responsable_id ; colonne(s) inconnue(s) : responsable");
    }

    @Test
    void colonneRepeteeRefusee() {
        lire(csv("types.csv", "id,nom,nom\n"));

        assertThat(erreursDeFichier()).containsExactly("types.csv | En-tête non conforme : colonne(s) répétée(s) : nom");
    }

    @Test
    void uneTableFournieDeuxFoisEstUneErreurSurLeSecondFichier() {
        List<FichierLu> lus = lire(
                csv("roles.csv", "id,nom,niveau,description\n"),
                csv("roles-bis.csv", "nom,id,description,niveau\n"));

        assertThat(erreursDeFichier()).containsExactly("roles-bis.csv | Table role déjà fournie par le fichier "
                + "« roles.csv » : un seul fichier par table");
        assertThat(lus).extracting(FichierLu::nom, FichierLu::valide)
                .containsExactly(org.assertj.core.groups.Tuple.tuple("roles.csv", true),
                        org.assertj.core.groups.Tuple.tuple("roles-bis.csv", false));
        ImportErreur erreur = erreurs.versEntites(null).get(0);
        assertThat(erreur.getTableCible()).isEqualTo("role");
        assertThat(erreur.getLignes()).isNull();
        assertThat(erreur.getOccurrences()).isEqualTo(1);
    }

    @Test
    void ligneAuMauvaisNombreDeChampsSignaleeSansValeurs() {
        List<FichierLu> lus = lire(csv("types.csv", "id,nom\n1,École,en trop\n2,Toby\n"));

        assertThat(lus.get(0).lignes()).hasSize(2);
        assertThat(lus.get(0).lignes().get(0).isChampsConformes()).isFalse();
        assertThat(lus.get(0).lignes().get(0).valeur("nom")).isNull();
        assertThat(lus.get(0).lignes().get(1).isChampsConformes()).isTrue();
    }

    @Test
    void fichierSansNom() {
        lire(new FichierSource(null, "id,nom\n".getBytes(StandardCharsets.UTF_8)));

        assertThat(erreursDeFichier()).containsExactly("(sans nom) | Extension non acceptée : le fichier doit être un .csv");
    }
}
