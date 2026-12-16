package com.anglikana.backoffice.service;

import com.anglikana.backoffice.repository.ClergeRepository;
import com.anglikana.backoffice.repository.DioceseRepository;
import com.anglikana.backoffice.repository.ReferencesImportRepository;
import com.anglikana.backoffice.repository.RoleRepository;
import com.anglikana.backoffice.repository.TypeRessourceRepository;
import com.anglikana.backoffice.service.ImportExecuteur.ResultatControle;
import com.anglikana.backoffice.service.LecteurCsv.FichierLu;
import com.anglikana.backoffice.service.LecteurCsv.FichierSource;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assumptions.assumeTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Contrôle des 11 fichiers réels de data/ (« ACA data v1 - &lt;table&gt;.csv »), corrigés à la source le
 * 2026-12-15, sans base : les rôles de V5 sont simulés, le reste de la base est vide. Le dossier data/
 * est exclu du dépôt (données personnelles) : sans lui, le test est ignoré. Aucune valeur n'est vérifiée.
 */
class ImportDonneesReellesTest {

    private static final Path DATA = Path.of("..", "data");

    @Test
    void lesFichiersDeDataPassentSansErreur() throws IOException {
        assumeTrue(Files.isDirectory(DATA), "dossier data/ absent");
        List<FichierSource> fichiers = new ArrayList<>();
        try (Stream<Path> chemins = Files.list(DATA)) {
            for (Path chemin : chemins.filter(chemin -> chemin.toString().endsWith(".csv")).sorted().toList()) {
                fichiers.add(new FichierSource(chemin.getFileName().toString(), Files.readAllBytes(chemin)));
            }
        }
        RoleRepository roles = mock(RoleRepository.class);
        when(roles.findAll()).thenReturn(ImportExecuteurTest.rolesV5());

        ResultatControle resultat = ImportExecuteurTest.executeur(roles, mock(TypeRessourceRepository.class),
                mock(ClergeRepository.class), mock(DioceseRepository.class), mock(ReferencesImportRepository.class))
                .controler(fichiers);

        assertThat(resultat.fichiers()).extracting(FichierLu::table).containsExactly(TableImport.values());
        assertThat(resultat.lignesLues()).isEqualTo(439);
        assertThat(ImportExecuteurTest.erreurs(resultat)).isEmpty();

        // Ressources sans église ou sans type (facultatifs depuis V6) acceptées.
        List<? extends LigneValidee<?>> ressources = resultat.lignes().get(TableImport.RESSOURCE);
        assertThat(ressources).hasSize(38);
        assertThat(ressources).filteredOn(ligne -> ligne.cible("eglise_id") == null).hasSize(7);
        assertThat(ressources).filteredOn(ligne -> ligne.cible("type_id") == null).hasSize(7);

        // Photo 3 (ligne 4) : ressource d'id 1 du fichier.
        LigneValidee<?> photoRessource = resultat.lignes().get(TableImport.PHOTO).get(2);
        assertThat(photoRessource.cible("entite_id").ligne()).isSameAs(ressources.get(0));
    }
}
