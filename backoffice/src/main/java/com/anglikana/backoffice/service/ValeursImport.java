package com.anglikana.backoffice.service;

import java.text.Normalizer;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Normalisation et analyse des valeurs lues dans les fichiers d'import, communes à toutes les tables.
 *
 * <p>Convention : une valeur est d'abord normalisée par {@link #normaliserTexte} (vide → null), puis
 * analysée par une méthode {@code lire...} qui renvoie null si le texte n'a pas le format attendu.
 * Aucune correction n'est devinée : ce qui n'est pas une simple normalisation est une erreur.</p>
 */
public final class ValeursImport {

    /** Date française stricte : jj/mm/aaaa (date de naissance du clergé). */
    public static final DateTimeFormatter FORMAT_DATE_FR =
            DateTimeFormatter.ofPattern("dd/MM/uuuu").withResolverStyle(ResolverStyle.STRICT);

    /** Date ISO stricte : aaaa-mm-jj (date d'ajout d'une photo). */
    public static final DateTimeFormatter FORMAT_DATE_ISO =
            DateTimeFormatter.ofPattern("uuuu-MM-dd").withResolverStyle(ResolverStyle.STRICT);

    private static final DateTimeFormatter FORMAT_HEURE =
            DateTimeFormatter.ofPattern("HH:mm[:ss]").withResolverStyle(ResolverStyle.STRICT);

    private static final Pattern TELEPHONE = Pattern.compile("(?:0|\\+261)(3[2-9]\\d{7})");
    private static final Pattern EMAIL = Pattern.compile("[^@\\s]+@[^@\\s]+\\.[A-Za-z]{2,}");
    private static final Pattern URL_HTTP = Pattern.compile("https?://[^\\s/?#]+\\.[^\\s/?#]+[^\\s]*",
            Pattern.CASE_INSENSITIVE);
    private static final Pattern ENTIER = Pattern.compile("[+-]?\\d{1,9}");
    private static final Pattern ESPACES = Pattern.compile("[\\s\\u00A0]+");
    private static final Pattern MARQUES_DIACRITIQUES = Pattern.compile("\\p{M}+");

    private ValeursImport() {
    }

    // ------------------------------------------------------------------ Normalisation

    /** Espaces de début et de fin retirés, espaces intérieurs réduits à un seul ; vide → null. */
    public static String normaliserTexte(String valeur) {
        if (valeur == null) {
            return null;
        }
        String texte = ESPACES.matcher(valeur).replaceAll(" ").strip();
        return texte.isEmpty() ? null : texte;
    }

    /** Forme de comparaison : sans accents, en minuscules, espaces réduits ; null → "". */
    public static String cleComparaison(String valeur) {
        String texte = normaliserTexte(valeur);
        if (texte == null) {
            return "";
        }
        String sansAccents = MARQUES_DIACRITIQUES.matcher(Normalizer.normalize(texte, Normalizer.Form.NFD))
                .replaceAll("");
        return sansAccents.toLowerCase(Locale.ROOT);
    }

    /**
     * Mobile malgache (préfixe 032 à 039), saisi en 034 12 345 67 ou +261 34 12 345 67, espaces
     * libres, mis sous la forme +261 34 12 345 67.
     *
     * @return null si le numéro n'a pas ce format
     */
    public static String normaliserTelephone(String valeur) {
        if (valeur == null) {
            return null;
        }
        Matcher matcher = TELEPHONE.matcher(ESPACES.matcher(valeur).replaceAll(""));
        if (!matcher.matches()) {
            return null;
        }
        String n = matcher.group(1);
        return "+261 " + n.substring(0, 2) + " " + n.substring(2, 4) + " " + n.substring(4, 7) + " " + n.substring(7);
    }

    /**
     * Chiffres d'un numéro, préfixe national remplacé par 261, pour comparer des numéros saisis
     * dans des formats différents (ceux déjà en base ne sont pas tous normalisés).
     *
     * @return null si le numéro est vide
     */
    public static String chiffresTelephone(String valeur) {
        if (valeur == null) {
            return null;
        }
        String chiffres = valeur.replaceAll("\\D", "");
        if (chiffres.isEmpty()) {
            return null;
        }
        if (chiffres.length() == 10 && chiffres.startsWith("0")) {
            return "261" + chiffres.substring(1);
        }
        return chiffres;
    }

    // ------------------------------------------------------------------ Analyse (null = format invalide)

    /** Entier (au plus 9 chiffres, signe facultatif) ; null si le texte n'en est pas un. */
    public static Integer lireEntier(String texte) {
        if (texte == null || !ENTIER.matcher(texte).matches()) {
            return null;
        }
        return Integer.valueOf(texte);
    }

    /** Date au format donné, contrôlée strictement (31/02 refusé) ; null si invalide. */
    public static LocalDate lireDate(String texte, DateTimeFormatter format) {
        if (texte == null) {
            return null;
        }
        try {
            return LocalDate.parse(texte, format);
        } catch (DateTimeParseException e) {
            return null;
        }
    }

    /** Heure HH:mm ou HH:mm:ss (00:00 à 23:59:59) ; null si invalide. */
    public static LocalTime lireHeure(String texte) {
        if (texte == null) {
            return null;
        }
        try {
            return LocalTime.parse(texte, FORMAT_HEURE);
        } catch (DateTimeParseException e) {
            return null;
        }
    }

    /** Adresse e-mail en minuscules (nom@domaine.tld) ; null si le format est invalide. */
    public static String lireEmail(String texte) {
        if (texte == null) {
            return null;
        }
        String email = texte.toLowerCase(Locale.ROOT);
        return EMAIL.matcher(email).matches() ? email : null;
    }

    /** Vrai si le texte est une URL http ou https avec un nom de domaine. */
    public static boolean estUrlHttp(String texte) {
        return texte != null && URL_HTTP.matcher(texte).matches();
    }
}
