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
 * Contrôle des 11 fichiers réels de data/ (« ACA data v1 - &lt;table&gt;.csv »), sans base : les rôles de
 * V5 sont simulés, le reste de la base est vide. Le dossier data/ est exclu du dépôt (données
 * personnelles) : sans lui, le test est ignoré. Seuls des numéros de ligne sont vérifiés.
 */
class ImportDonneesReellesTest {

    private static final Path DATA = Path.of("..", "data");

    @Test
    void lesFichiersDeDataSontRefusesPourLesErreursConnues() throws IOException {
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
        assertThat(ImportExecuteurTest.erreurs(resultat)).containsExactly(
                "ACA data v1 - clerge.csv | email | Format invalide (attendu : nom@domaine.tld) | 9",
                "ACA data v1 - clerge.csv | role_id | Doit être un entier strictement positif | 24,70",
                "ACA data v1 - clerge.csv | telephone | Format invalide (attendu : mobile malgache, 03X XX XXX XX "
                        + "ou +261 3X XX XXX XX) | 72",
                "ACA data v1 - eglise.csv | paroisse_id | Valeur obligatoire | 222",
                "ACA data v1 - horaire_culte.csv | id | Identifiant en double dans le fichier | 2-3",
                "ACA data v1 - photos.csv | entite_id | Introuvable dans le fichier de la table ressource "
                        + "(aucune ligne de même id) | 4",
                "ACA data v1 - ressource.csv | eglise_id | Valeur obligatoire | 17,27-31,38",
                "ACA data v1 - ressource.csv | type_id | Valeur obligatoire | 18,27-29,34-35,38");
        assertThat(resultat.erreurs().getTotal()).isEqualTo(22);
    }
}
