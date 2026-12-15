package com.anglikana.backoffice.service;

import com.anglikana.backoffice.entity.ImportErreur;
import com.anglikana.backoffice.entity.ImportJob;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.TreeSet;

import static org.assertj.core.api.Assertions.assertThat;

/** Regroupement des erreurs identiques (fichier, colonne, description) en une seule ligne. */
class CollecteurErreursImportTest {

    private static final String TELEPHONE_INVALIDE = "Format invalide (attendu : mobile malgache)";

    @Test
    void erreursIdentiquesRegroupeesEnUneSeuleLigneAvecDesPlages() {
        CollecteurErreursImport erreurs = new CollecteurErreursImport();
        for (int ligne : new int[] {9, 2, 3, 4, 17, 3}) {
            erreurs.ajouter("clerge.csv", "clerge", "telephone", TELEPHONE_INVALIDE, ligne);
        }

        ImportJob job = ImportJob.builder().id(7).build();
        List<ImportErreur> lignes = erreurs.versEntites(job);

        assertThat(lignes).hasSize(1);
        ImportErreur erreur = lignes.get(0);
        assertThat(erreur.getJob()).isSameAs(job);
        assertThat(erreur.getNomFichier()).isEqualTo("clerge.csv");
        assertThat(erreur.getTableCible()).isEqualTo("clerge");
        assertThat(erreur.getColonne()).isEqualTo("telephone");
        assertThat(erreur.getDescription()).isEqualTo(TELEPHONE_INVALIDE);
        assertThat(erreur.getLignes()).isEqualTo("2-4,9,17");
        assertThat(erreur.getOccurrences()).isEqualTo(5);
        assertThat(erreurs.getTotal()).isEqualTo(5);
    }

    @Test
    void memeDescriptionDansDeuxFichiersOuDeuxColonnesDonneDeuxLignes() {
        CollecteurErreursImport erreurs = new CollecteurErreursImport();
        erreurs.ajouter("eglise.csv", "eglise", "nom", "Valeur obligatoire", 2);
        erreurs.ajouter("paroisse.csv", "paroisse", "nom", "Valeur obligatoire", 2);
        erreurs.ajouter("eglise.csv", "eglise", "paroisse_id", "Valeur obligatoire", 2);

        assertThat(erreurs.versEntites(null)).extracting(ImportErreur::getNomFichier, ImportErreur::getColonne)
                .containsExactly(
                        org.assertj.core.groups.Tuple.tuple("eglise.csv", "nom"),
                        org.assertj.core.groups.Tuple.tuple("eglise.csv", "paroisse_id"),
                        org.assertj.core.groups.Tuple.tuple("paroisse.csv", "nom"));
    }

    @Test
    void erreurDeFichierSansLignesComptee() {
        CollecteurErreursImport erreurs = new CollecteurErreursImport();
        erreurs.ajouterErreurFichier("notes.txt", null, "Extension non acceptée");
        erreurs.ajouterErreurFichier("notes.txt", null, "Extension non acceptée");

        ImportErreur erreur = erreurs.versEntites(null).get(0);
        assertThat(erreur.getLignes()).isNull();
        assertThat(erreur.getColonne()).isNull();
        assertThat(erreur.getOccurrences()).isEqualTo(1);
        assertThat(erreurs.getTotal()).isEqualTo(1);
        assertThat(erreurs.estVide()).isFalse();
    }

    @Test
    void fusionDesCollecteursDeFichiersControlesEnParallele() {
        CollecteurErreursImport premier = new CollecteurErreursImport();
        premier.ajouter("clerge.csv", "clerge", "email", "Format invalide", 5);
        CollecteurErreursImport second = new CollecteurErreursImport();
        second.ajouter("clerge.csv", "clerge", "email", "Format invalide", 6);
        second.ajouter("clerge.csv", "clerge", "email", "Format invalide", 5);
        second.ajouterErreurFichier("x.csv", null, "Fichier vide");

        CollecteurErreursImport total = new CollecteurErreursImport();
        total.fusionner(premier);
        total.fusionner(second);

        assertThat(total.getTotal()).isEqualTo(3);
        assertThat(total.versEntites(null)).extracting(ImportErreur::getLignes)
                .containsExactly("5-6", null);
    }

    @Test
    void usageSansFichierConserve() {
        CollecteurErreursImport erreurs = new CollecteurErreursImport();
        erreurs.ajouter("nom", "Valeur obligatoire", 4);
        erreurs.ajouter("nom", "Valeur obligatoire", 3);

        assertThat(erreurs.versDTO()).singleElement().satisfies(dto -> {
            assertThat(dto.getLignes()).isEqualTo("3-4");
            assertThat(dto.getOccurrences()).isEqualTo(2);
        });
        assertThat(erreurs.versEntites(null).get(0).getNomFichier()).isEmpty();
    }

    @Test
    void plages() {
        assertThat(CollecteurErreursImport.enPlages(new TreeSet<>(List.of(1)))).isEqualTo("1");
        assertThat(CollecteurErreursImport.enPlages(new TreeSet<>(List.of(1, 2, 3, 5, 7, 8)))).isEqualTo("1-3,5,7-8");
    }
}
