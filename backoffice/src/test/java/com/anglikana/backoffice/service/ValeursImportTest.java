package com.anglikana.backoffice.service;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalTime;

import static org.assertj.core.api.Assertions.assertThat;

/** Normalisation et analyse des valeurs des fichiers d'import. */
class ValeursImportTest {

    @Test
    void texteNormaliseEtVideDevientNull() {
        assertThat(ValeursImport.normaliserTexte("  RANARIVELO  ")).isEqualTo("RANARIVELO");
        assertThat(ValeursImport.normaliserTexte("arsidiakoneria   atsinanana")).isEqualTo("arsidiakoneria atsinanana");
        assertThat(ValeursImport.normaliserTexte("   ")).isNull();
        assertThat(ValeursImport.normaliserTexte(null)).isNull();
    }

    @Test
    void cleDeComparaisonSansAccentsNiCasse() {
        assertThat(ValeursImport.cleComparaison("  Évêque  ")).isEqualTo("eveque");
        assertThat(ValeursImport.cleComparaison("Presbytère")).isEqualTo(ValeursImport.cleComparaison("PRESBYTERE"));
        assertThat(ValeursImport.cleComparaison(null)).isEmpty();
    }

    @Test
    void telephoneMalgache() {
        assertThat(ValeursImport.normaliserTelephone("034 84 372 18")).isEqualTo("+261 34 84 372 18");
        assertThat(ValeursImport.normaliserTelephone("+261391234567")).isEqualTo("+261 39 12 345 67");
        assertThat(ValeursImport.normaliserTelephone("031 12 345 67")).isNull();
        assertThat(ValeursImport.chiffresTelephone("034 12 345 67")).isEqualTo("261341234567");
        assertThat(ValeursImport.chiffresTelephone("")).isNull();
    }

    @Test
    void entier() {
        assertThat(ValeursImport.lireEntier("138")).isEqualTo(138);
        assertThat(ValeursImport.lireEntier("-1")).isEqualTo(-1);
        assertThat(ValeursImport.lireEntier("1.5")).isNull();
        assertThat(ValeursImport.lireEntier("12a")).isNull();
        assertThat(ValeursImport.lireEntier("9999999999")).isNull();
        assertThat(ValeursImport.lireEntier(null)).isNull();
    }

    @Test
    void datesStrictes() {
        assertThat(ValeursImport.lireDate("16/11/2026", ValeursImport.FORMAT_DATE_FR)).isEqualTo(LocalDate.of(2026, 11, 16));
        assertThat(ValeursImport.lireDate("2026-11-16", ValeursImport.FORMAT_DATE_ISO)).isEqualTo(LocalDate.of(2026, 11, 16));
        assertThat(ValeursImport.lireDate("31/02/2026", ValeursImport.FORMAT_DATE_FR)).isNull();
        assertThat(ValeursImport.lireDate("2026-11-16", ValeursImport.FORMAT_DATE_FR)).isNull();
        assertThat(ValeursImport.lireDate("16/11/2026", ValeursImport.FORMAT_DATE_ISO)).isNull();
    }

    @Test
    void heures() {
        assertThat(ValeursImport.lireHeure("08:45:00")).isEqualTo(LocalTime.of(8, 45));
        assertThat(ValeursImport.lireHeure("09:30")).isEqualTo(LocalTime.of(9, 30));
        assertThat(ValeursImport.lireHeure("24:00")).isNull();
        assertThat(ValeursImport.lireHeure("8h30")).isNull();
    }

    @Test
    void emailEtUrl() {
        assertThat(ValeursImport.lireEmail("Jean@Exemple.MG")).isEqualTo("jean@exemple.mg");
        assertThat(ValeursImport.lireEmail("jean@exemple,mg")).isNull();
        assertThat(ValeursImport.estUrlHttp("https://web.facebook.com/eemsantajaona")).isTrue();
        assertThat(ValeursImport.estUrlHttp("http://example.com/photos/a.jpg")).isTrue();
        assertThat(ValeursImport.estUrlHttp("ftp://example.com/a.jpg")).isFalse();
        assertThat(ValeursImport.estUrlHttp("https://localhost")).isFalse();
    }
}
