package com.anglikana.backoffice.service;

import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

/** Mapping de l'import généralisé : détection de la table par l'en-tête et ordre de traitement. */
class TableImportTest {

    /** En-têtes des 11 fichiers de data/ (« ACA data v1 - <table>.csv »), copiés tels quels. */
    private static final Map<String, TableImport> EN_TETES_DES_FICHIERS = Map.ofEntries(
            Map.entry("id,nom,niveau,description", TableImport.ROLE),
            Map.entry("id,nom", TableImport.TYPE_RESSOURCE),
            Map.entry("id,nom,prenom,date_naissance,hierarchie,telephone,email,role_id", TableImport.CLERGE),
            Map.entry("id,nom,carte_qgis,presentation,coordonnees,responsable_id", TableImport.DIOCESE),
            Map.entry("id,nom,carte_qgis,diocese_id,responsable_id", TableImport.REGION),
            Map.entry("id,nom,carte_qgis,region_id,responsable_id", TableImport.DISTRICT),
            Map.entry("id,nom,carte_qgis,district_id,responsable_id", TableImport.PAROISSE),
            Map.entry("id,nom,adresse,localisation,historique,paroisse_id,responsable_id,lien_facebook", TableImport.EGLISE),
            Map.entry("id,nom,adresse,localisation,type_id,eglise_id,responsable_id", TableImport.RESSOURCE),
            Map.entry("id,jour,libelle,debut,fin,eglise_id", TableImport.HORAIRE_CULTE),
            Map.entry("id,url,description,date_ajout,type_entite,entite_id", TableImport.PHOTO));

    private static List<String> colonnes(String enTete) {
        return Arrays.asList(enTete.split(","));
    }

    @Test
    void lesOnzeEnTetesDesFichiersDeDataSontReconnus() {
        EN_TETES_DES_FICHIERS.forEach((enTete, table) ->
                assertThat(TableImport.detecter(colonnes(enTete))).as(enTete).contains(table));
        assertThat(EN_TETES_DES_FICHIERS.values()).containsExactlyInAnyOrder(TableImport.values());
    }

    @Test
    void lOrdreDesColonnesEstLibre() {
        assertThat(TableImport.detecter(List.of("responsable_id", "region_id", "carte_qgis", "nom", "id")))
                .contains(TableImport.DISTRICT);
    }

    @Test
    void unEnTeteIncompletOuEnTropNEstPasReconnu() {
        assertThat(TableImport.detecter(List.of("id", "nom", "carte_qgis", "region_id"))).isEmpty();
        assertThat(TableImport.detecter(List.of("id", "nom", "niveau", "description", "autre"))).isEmpty();
        assertThat(TableImport.detecter(List.of())).isEmpty();
    }

    @Test
    void chaqueEnsembleDeColonnesEstUnique() {
        Set<Set<String>> ensembles = new HashSet<>();
        for (TableImport table : TableImport.values()) {
            assertThat(ensembles.add(new HashSet<>(table.getColonnes()))).as(table.getNom()).isTrue();
        }
    }

    @Test
    void ordreDeTraitementDuReferentielAuxFeuilles() {
        assertThat(TableImport.dansLOrdre()).extracting(TableImport::getNom).containsExactly(
                "role", "type_ressource", "clerge", "diocese", "region", "district", "paroisse", "eglise",
                "ressource", "horaire_culte", "photo");
        assertThat(TableImport.ROLE.getOrdre()).isEqualTo(1);
        assertThat(TableImport.PHOTO.getOrdre()).isEqualTo(11);
    }

    @Test
    void uneTableNeReferenceQueDesTablesTraiteesAvantElle() {
        for (TableImport table : TableImport.values()) {
            for (TableImport.Reference reference : table.getReferences()) {
                assertThat(reference.table().getOrdre()).as(table.getNom() + "." + reference.colonne())
                        .isLessThan(table.getOrdre());
                assertThat(table.getColonnes()).contains(reference.colonne());
            }
        }
        assertThat(TableImport.REGION.getReferences()).extracting(TableImport.Reference::table)
                .containsExactly(TableImport.DIOCESE, TableImport.CLERGE);
        // Depuis V6, une ressource peut n'avoir ni type ni église.
        assertThat(TableImport.RESSOURCE.getReferences()).noneMatch(TableImport.Reference::obligatoire);
        assertThat(TableImport.REGION.getReferences()).extracting(TableImport.Reference::obligatoire)
                .containsExactly(true, false);
    }

    @Test
    void idFacultatifPourLesSeulesTablesFeuilles() {
        assertThat(TableImport.dansLOrdre().stream().filter(table -> !table.isIdObligatoire()))
                .containsExactly(TableImport.RESSOURCE, TableImport.HORAIRE_CULTE, TableImport.PHOTO);
        assertThat(TableImport.dansLOrdre().stream().filter(TableImport::isReferentiel))
                .containsExactly(TableImport.ROLE, TableImport.TYPE_RESSOURCE);
    }

    @Test
    void tableLaPlusProcheDUnEnTeteNonReconnu() {
        assertThat(TableImport.plusProche(List.of("id", "nom", "carte_qgis", "paroisse_id", "responsable_id",
                "adresse", "localisation", "historique"))).contains(TableImport.EGLISE);
        assertThat(TableImport.plusProche(List.of("x", "y"))).isEmpty();
    }
}
