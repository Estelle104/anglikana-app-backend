package com.anglikana.backoffice.service;

import com.anglikana.backoffice.mapper.GeometrieMapper;
import com.anglikana.backoffice.service.LecteurCsv.LigneCsv;

import org.locationtech.jts.geom.Point;
import org.locationtech.jts.geom.Polygon;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * Contrôle des valeurs d'une ligne : chaque méthode lit une colonne, la normalise, la contrôle et
 * renvoie la valeur analysée, ou null en consignant l'erreur (colonne, règle, ligne). La valeur
 * fautive n'apparaît jamais dans les messages.
 */
public final class ControleLigne {

    static final String OBLIGATOIRE = "Valeur obligatoire";
    static final String ENTIER_POSITIF = "Doit être un entier strictement positif";

    private final String fichier;
    private final TableImport table;
    private final LigneCsv ligne;
    private final CollecteurErreursImport erreurs;
    private boolean enErreur;

    public ControleLigne(String fichier, TableImport table, LigneCsv ligne, CollecteurErreursImport erreurs) {
        this.fichier = fichier;
        this.table = table;
        this.ligne = ligne;
        this.erreurs = erreurs;
    }

    public int numero() {
        return ligne.getNumero();
    }

    /** Vrai si au moins une erreur a été consignée pour cette ligne. */
    public boolean aDesErreurs() {
        return enErreur;
    }

    /** Consigne une erreur sur une colonne (null : toute la ligne). */
    public void erreur(String colonne, String description) {
        enErreur = true;
        erreurs.ajouter(fichier, table.getNom(), colonne, description, ligne.getNumero());
    }

    /** Texte normalisé (espaces réduits, vide → null), longueur maximale en base contrôlée. */
    public String texte(String colonne, boolean obligatoire, Integer longueurMax) {
        String valeur = ValeursImport.normaliserTexte(ligne.valeur(colonne));
        if (valeur == null) {
            if (obligatoire) {
                erreur(colonne, OBLIGATOIRE);
            }
            return null;
        }
        if (longueurMax != null && valeur.length() > longueurMax) {
            erreur(colonne, longueurMax + " caractères au maximum");
            return null;
        }
        return valeur;
    }

    /** Entier strictement positif (identifiant ou référence). */
    public Integer entierPositif(String colonne, boolean obligatoire) {
        String texte = texte(colonne, obligatoire, null);
        if (texte == null) {
            return null;
        }
        Integer valeur = ValeursImport.lireEntier(texte);
        if (valeur == null || valeur < 1) {
            erreur(colonne, ENTIER_POSITIF);
            return null;
        }
        return valeur;
    }

    /** Entier quelconque, borné par {@code minimum}. */
    public Integer entier(String colonne, boolean obligatoire, int minimum) {
        String texte = texte(colonne, obligatoire, null);
        if (texte == null) {
            return null;
        }
        Integer valeur = ValeursImport.lireEntier(texte);
        if (valeur == null) {
            erreur(colonne, "Doit être un nombre entier");
            return null;
        }
        if (valeur < minimum) {
            erreur(colonne, "Doit être supérieur ou égal à " + minimum);
            return null;
        }
        return valeur;
    }

    /** Date au format donné, pas dans le futur. */
    public LocalDate datePassee(String colonne, boolean obligatoire, DateTimeFormatter format, String formatAttendu) {
        String texte = texte(colonne, obligatoire, null);
        if (texte == null) {
            return null;
        }
        LocalDate date = ValeursImport.lireDate(texte, format);
        if (date == null) {
            erreur(colonne, "Date invalide (format attendu : " + formatAttendu + ")");
            return null;
        }
        if (date.isAfter(LocalDate.now())) {
            erreur(colonne, "Date dans le futur");
            return null;
        }
        return date;
    }

    /** Heure HH:mm ou HH:mm:ss. */
    public LocalTime heure(String colonne, boolean obligatoire) {
        String texte = texte(colonne, obligatoire, null);
        if (texte == null) {
            return null;
        }
        LocalTime heure = ValeursImport.lireHeure(texte);
        if (heure == null) {
            erreur(colonne, "Heure invalide (format attendu : HH:mm ou HH:mm:ss)");
        }
        return heure;
    }

    /** Mobile malgache, mis au format +261 3X XX XXX XX. */
    public String telephone(String colonne) {
        String texte = texte(colonne, false, null);
        if (texte == null) {
            return null;
        }
        String telephone = ValeursImport.normaliserTelephone(texte);
        if (telephone == null) {
            erreur(colonne, "Format invalide (attendu : mobile malgache, 03X XX XXX XX ou +261 3X XX XXX XX)");
        }
        return telephone;
    }

    /** Adresse e-mail en minuscules. */
    public String email(String colonne, int longueurMax) {
        String texte = texte(colonne, false, null);
        if (texte == null) {
            return null;
        }
        String email = ValeursImport.lireEmail(texte);
        if (email == null) {
            erreur(colonne, "Format invalide (attendu : nom@domaine.tld)");
            return null;
        }
        if (email.length() > longueurMax) {
            erreur(colonne, longueurMax + " caractères au maximum");
            return null;
        }
        return email;
    }

    /** Adresse http ou https. */
    public String url(String colonne, boolean obligatoire, int longueurMax) {
        String texte = texte(colonne, obligatoire, longueurMax);
        if (texte == null) {
            return null;
        }
        if (!ValeursImport.estUrlHttp(texte)) {
            erreur(colonne, "Adresse invalide (attendu : http:// ou https:// suivi d'un nom de domaine)");
            return null;
        }
        return texte;
    }

    /**
     * Valeur d'une liste fermée, comparée sans accents ni casse.
     *
     * @return la valeur sous sa forme canonique (celle de la liste)
     */
    public String parmi(String colonne, boolean obligatoire, List<String> valeurs) {
        String texte = texte(colonne, obligatoire, null);
        if (texte == null) {
            return null;
        }
        String cle = ValeursImport.cleComparaison(texte);
        for (String valeur : valeurs) {
            if (ValeursImport.cleComparaison(valeur).equals(cle)) {
                return valeur;
            }
        }
        erreur(colonne, "Valeur non acceptée (attendu : " + String.join(", ", valeurs) + ")");
        return null;
    }

    /** POINT(longitude latitude) en WKT, WGS 84. */
    public Point point(String colonne) {
        String texte = texte(colonne, false, null);
        try {
            return GeometrieMapper.pointDepuisWkt(texte);
        } catch (IllegalArgumentException e) {
            erreur(colonne, e.getMessage());
            return null;
        }
    }

    /** POLYGON en WKT, d'un seul tenant, WGS 84. */
    public Polygon polygone(String colonne) {
        String texte = texte(colonne, false, null);
        try {
            return GeometrieMapper.depuisWkt(texte);
        } catch (IllegalArgumentException e) {
            erreur(colonne, e.getMessage());
            return null;
        }
    }
}
