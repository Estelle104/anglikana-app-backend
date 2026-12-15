package com.anglikana.backoffice.service;

import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVRecord;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Lecture d'un fichier CSV importé, commune à tous les imports. Contrôle le fichier dans son
 * ensemble (présence, extension, taille, encodage, en-tête) et renvoie ses lignes ; les règles
 * propres à chaque colonne relèvent du service de l'import.
 *
 * <p>Format accepté : UTF-8 (avec ou sans BOM), séparateur virgule, guillemets RFC 4180, en-tête
 * obligatoire en première ligne. Le fichier est lu en mémoire et n'est jamais stocké.</p>
 */
public final class LecteurCsv {

    /** Taille maximale d'un fichier importé : 1 Mo. */
    public static final long TAILLE_MAX_OCTETS = 1024 * 1024;

    /** Nombre maximal de lignes de données par fichier. */
    public static final int MAX_LIGNES = 10_000;

    private static final CSVFormat FORMAT = CSVFormat.RFC4180.builder()
            .setIgnoreEmptyLines(false)
            .build();

    private LecteurCsv() {
    }

    /**
     * Lit un fichier CSV dont l'en-tête doit contenir exactement les colonnes attendues, dans un
     * ordre quelconque.
     *
     * @return les lignes de données, dans l'ordre du fichier (lignes vides ignorées)
     * @throws ImportCsvException 400 si le fichier est absent, vide, mal encodé, mal formé ou si son
     *                            en-tête n'est pas conforme ; 413 s'il dépasse {@link #TAILLE_MAX_OCTETS}
     */
    public static List<LigneCsv> lire(MultipartFile fichier, List<String> colonnesAttendues) {
        controlerFichier(fichier);
        String texte = decoder(fichier);

        List<CSVRecord> enregistrements;
        try (CSVParser parser = CSVParser.parse(texte, FORMAT)) {
            enregistrements = parser.getRecords();
        } catch (IOException | UncheckedIOException | IllegalStateException e) {
            throw new ImportCsvException(ImportCsvException.REQUETE_INVALIDE,
                    "Fichier CSV mal formé : une valeur entre guillemets n'est pas fermée.");
        }

        int indexEnTete = premierEnregistrementNonVide(enregistrements);
        if (indexEnTete < 0) {
            throw new ImportCsvException(ImportCsvException.REQUETE_INVALIDE,
                    "En-tête absent : la première ligne doit contenir les noms des colonnes ("
                            + String.join(", ", colonnesAttendues) + ").");
        }
        List<String> enTete = new ArrayList<>();
        enregistrements.get(indexEnTete).forEach(nom -> enTete.add(nom.strip()));
        controlerEnTete(enTete, colonnesAttendues);

        List<LigneCsv> lignes = new ArrayList<>();
        for (int i = indexEnTete + 1; i < enregistrements.size(); i++) {
            CSVRecord enregistrement = enregistrements.get(i);
            if (estVide(enregistrement)) {
                continue;
            }
            if (lignes.size() == MAX_LIGNES) {
                throw new ImportCsvException(ImportCsvException.REQUETE_INVALIDE,
                        "Fichier trop long : au plus " + MAX_LIGNES + " lignes de données par import.");
            }
            lignes.add(versLigne(enregistrement, enTete));
        }
        return lignes;
    }

    private static void controlerFichier(MultipartFile fichier) {
        if (fichier == null || fichier.isEmpty()) {
            throw new ImportCsvException(ImportCsvException.REQUETE_INVALIDE,
                    "Fichier absent ou vide : envoyer un fichier CSV dans le champ « fichier ».");
        }
        String nom = fichier.getOriginalFilename();
        if (nom == null || !nom.toLowerCase(Locale.ROOT).endsWith(".csv")) {
            throw new ImportCsvException(ImportCsvException.REQUETE_INVALIDE,
                    "Extension non acceptée : le fichier doit être un .csv.");
        }
        if (fichier.getSize() > TAILLE_MAX_OCTETS) {
            throw new ImportCsvException(ImportCsvException.FICHIER_TROP_GROS,
                    "Fichier trop volumineux : 1 Mo au maximum.");
        }
    }

    /** Décodage UTF-8 strict : un octet invalide refuse le fichier au lieu d'être remplacé. */
    private static String decoder(MultipartFile fichier) {
        try {
            String texte = StandardCharsets.UTF_8.newDecoder()
                    .onMalformedInput(CodingErrorAction.REPORT)
                    .onUnmappableCharacter(CodingErrorAction.REPORT)
                    .decode(ByteBuffer.wrap(fichier.getBytes()))
                    .toString();
            return texte.startsWith("﻿") ? texte.substring(1) : texte;
        } catch (CharacterCodingException e) {
            throw new ImportCsvException(ImportCsvException.REQUETE_INVALIDE,
                    "Encodage non accepté : le fichier doit être enregistré en UTF-8.");
        } catch (IOException e) {
            throw new ImportCsvException(ImportCsvException.REQUETE_INVALIDE,
                    "Fichier illisible.");
        }
    }

    private static void controlerEnTete(List<String> enTete, List<String> colonnesAttendues) {
        Set<String> vues = new LinkedHashSet<>();
        Set<String> repetees = new LinkedHashSet<>();
        Set<String> inconnues = new LinkedHashSet<>();
        for (String nom : enTete) {
            if (!vues.add(nom)) {
                repetees.add(nom);
            }
            if (!colonnesAttendues.contains(nom)) {
                inconnues.add(nom.isEmpty() ? "(sans nom)" : nom);
            }
        }
        List<String> manquantes = colonnesAttendues.stream().filter(nom -> !vues.contains(nom)).toList();

        if (manquantes.isEmpty() && inconnues.isEmpty() && repetees.isEmpty()) {
            return;
        }
        List<String> motifs = new ArrayList<>();
        if (!manquantes.isEmpty()) {
            motifs.add("colonne(s) manquante(s) : " + String.join(", ", manquantes));
        }
        if (!inconnues.isEmpty()) {
            motifs.add("colonne(s) inconnue(s) : " + String.join(", ", inconnues));
        }
        if (!repetees.isEmpty()) {
            motifs.add("colonne(s) répétée(s) : " + String.join(", ", repetees));
        }
        throw new ImportCsvException(ImportCsvException.REQUETE_INVALIDE,
                "En-tête non conforme : " + String.join(" ; ", motifs)
                        + ". Colonnes attendues : " + String.join(", ", colonnesAttendues) + ".");
    }

    private static int premierEnregistrementNonVide(List<CSVRecord> enregistrements) {
        for (int i = 0; i < enregistrements.size(); i++) {
            if (!estVide(enregistrements.get(i))) {
                return i;
            }
        }
        return -1;
    }

    private static boolean estVide(CSVRecord enregistrement) {
        return enregistrement.size() == 1 && enregistrement.get(0).isBlank();
    }

    private static LigneCsv versLigne(CSVRecord enregistrement, List<String> enTete) {
        boolean conforme = enregistrement.size() == enTete.size();
        Map<String, String> valeurs = new HashMap<>();
        if (conforme) {
            for (int i = 0; i < enTete.size(); i++) {
                valeurs.put(enTete.get(i), enregistrement.get(i));
            }
        }
        return new LigneCsv((int) enregistrement.getRecordNumber(), valeurs, conforme);
    }

    /** Une ligne de données du fichier. */
    public static final class LigneCsv {

        private final int numero;
        private final Map<String, String> valeurs;
        private final boolean champsConformes;

        public LigneCsv(int numero, Map<String, String> valeurs, boolean champsConformes) {
            this.numero = numero;
            this.valeurs = Collections.unmodifiableMap(valeurs);
            this.champsConformes = champsConformes;
        }

        /** Numéro de la ligne dans le fichier (en-tête = 1). */
        public int getNumero() { return numero; }

        /** Valeur brute d'une colonne ; null si la ligne n'a pas le bon nombre de champs. */
        public String valeur(String colonne) { return valeurs.get(colonne); }

        /** Faux si la ligne n'a pas autant de champs que l'en-tête : ses valeurs sont alors vides. */
        public boolean isChampsConformes() { return champsConformes; }
    }
}
