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
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Lecture des fichiers CSV importés, commune à tous les imports. Contrôle chaque fichier dans son
 * ensemble (extension, taille, encodage, guillemets, en-tête, nombre de lignes) et renvoie ses lignes ;
 * les règles propres à chaque colonne relèvent du traitement de chaque table.
 *
 * <p>Format accepté : UTF-8 (avec ou sans BOM), séparateur virgule, guillemets RFC 4180, en-tête
 * obligatoire en première ligne. Les fichiers sont lus en mémoire et ne sont jamais stockés.</p>
 *
 * <p>Import généralisé ({@link #lireLot}) : la table de chaque fichier est détectée par son en-tête
 * ({@link TableImport#detecter}). Une erreur de fichier est consignée dans le collecteur et n'empêche
 * pas la lecture des autres fichiers.</p>
 */
public final class LecteurCsv {

    /** Taille maximale d'un fichier importé : 1 Mo. */
    public static final long TAILLE_MAX_OCTETS = 1024 * 1024;

    /** Nombre maximal de lignes de données par fichier. */
    public static final int MAX_LIGNES = 10_000;

    static final String SANS_NOM = "(sans nom)";

    private static final CSVFormat FORMAT = CSVFormat.RFC4180.builder()
            .setIgnoreEmptyLines(false)
            .build();

    private LecteurCsv() {
    }

    // ------------------------------------------------------------------ Import généralisé

    /**
     * Lit les fichiers d'un import généralisé. Chaque fichier lisible reçoit sa table, détectée par
     * son en-tête. Sont consignés comme erreurs de fichier, sans bloquer les autres fichiers :
     * extension, fichier vide, taille, encodage, guillemets non fermés, en-tête absent, répété ou non
     * reconnu, nombre de lignes, et table déjà fournie par un autre fichier.
     *
     * @return un résultat par fichier reçu, trié dans l'ordre de traitement des tables (fichiers sans
     *         table reconnue à la fin, dans l'ordre d'envoi)
     */
    public static List<FichierLu> lireLot(List<FichierSource> fichiers, CollecteurErreursImport erreurs) {
        List<FichierLu> resultats = new ArrayList<>();
        Map<TableImport, String> fichierParTable = new EnumMap<>(TableImport.class);
        for (FichierSource source : fichiers) {
            String nom = nomAffiche(source.nom());
            FichierLu lu;
            try {
                lu = lireFichier(nom, source.contenu());
            } catch (ErreurFichier e) {
                erreurs.ajouterErreurFichier(nom, e.table != null ? e.table.getNom() : null, e.getMessage());
                resultats.add(new FichierLu(nom, e.table, List.of(), false));
                continue;
            }
            String premier = fichierParTable.putIfAbsent(lu.table(), nom);
            if (premier != null) {
                erreurs.ajouterErreurFichier(nom, lu.table().getNom(), "Table " + lu.table().getNom()
                        + " déjà fournie par le fichier « " + premier + " » : un seul fichier par table");
                resultats.add(new FichierLu(nom, lu.table(), lu.lignes(), false));
                continue;
            }
            resultats.add(lu);
        }
        // Tri stable : à table égale (doublon), l'ordre d'envoi est conservé.
        resultats.sort(Comparator.comparingInt(fichier -> fichier.table() != null
                ? fichier.table().getOrdre() : Integer.MAX_VALUE));
        return resultats;
    }

    private static FichierLu lireFichier(String nom, byte[] contenu) {
        if (!nom.toLowerCase(Locale.ROOT).endsWith(".csv")) {
            throw new ErreurFichier(null, "Extension non acceptée : le fichier doit être un .csv");
        }
        if (contenu == null || contenu.length == 0) {
            throw new ErreurFichier(null, "Fichier vide");
        }
        if (contenu.length > TAILLE_MAX_OCTETS) {
            throw new ErreurFichier(null, "Fichier trop volumineux : 1 Mo au maximum");
        }
        String texte;
        try {
            texte = decoder(contenu);
        } catch (CharacterCodingException e) {
            throw new ErreurFichier(null, "Encodage non accepté : le fichier doit être enregistré en UTF-8");
        }
        List<CSVRecord> enregistrements;
        try {
            enregistrements = analyser(texte);
        } catch (ImportCsvException e) {
            throw new ErreurFichier(null, "Fichier CSV mal formé : une valeur entre guillemets n'est pas fermée");
        }

        int indexEnTete = premierEnregistrementNonVide(enregistrements);
        if (indexEnTete < 0) {
            throw new ErreurFichier(null, "En-tête absent : la première ligne doit contenir les noms des colonnes");
        }
        List<String> enTete = new ArrayList<>();
        enregistrements.get(indexEnTete).forEach(colonne -> enTete.add(colonne.strip().toLowerCase(Locale.ROOT)));

        Set<String> repetees = repetees(enTete);
        if (!repetees.isEmpty()) {
            throw new ErreurFichier(null, "En-tête non conforme : colonne(s) répétée(s) : " + String.join(", ", repetees));
        }
        TableImport table = TableImport.detecter(enTete)
                .orElseThrow(() -> new ErreurFichier(null, messageEnTeteInconnu(enTete)));

        List<LigneCsv> lignes = lignesDeDonnees(enregistrements, indexEnTete, enTete);
        if (lignes == null) {
            throw new ErreurFichier(table, "Fichier trop long : au plus " + MAX_LIGNES + " lignes de données par fichier");
        }
        return new FichierLu(nom, table, lignes, true);
    }

    /** Message d'un en-tête reconnu par aucune table, avec l'écart à la table la plus proche. */
    private static String messageEnTeteInconnu(List<String> enTete) {
        StringBuilder message = new StringBuilder("En-tête non reconnu : ses colonnes ne correspondent à aucune table");
        TableImport.plusProche(enTete).ifPresent(proche -> {
            List<String> manquantes = proche.getColonnes().stream().filter(colonne -> !enTete.contains(colonne)).toList();
            List<String> inconnues = enTete.stream().filter(colonne -> !proche.getColonnes().contains(colonne))
                    .map(colonne -> colonne.isEmpty() ? SANS_NOM : colonne).toList();
            message.append(". Table la plus proche : ").append(proche.getNom());
            if (!manquantes.isEmpty()) {
                message.append(" ; colonne(s) manquante(s) : ").append(String.join(", ", manquantes));
            }
            if (!inconnues.isEmpty()) {
                message.append(" ; colonne(s) inconnue(s) : ").append(String.join(", ", inconnues));
            }
        });
        return message.toString();
    }

    private static String nomAffiche(String nom) {
        return nom == null || nom.isBlank() ? SANS_NOM : nom.strip();
    }

    // ------------------------------------------------------------------ Import d'un fichier (clergé)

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
        String texte;
        try {
            texte = decoder(fichier.getBytes());
        } catch (CharacterCodingException e) {
            throw new ImportCsvException(ImportCsvException.REQUETE_INVALIDE,
                    "Encodage non accepté : le fichier doit être enregistré en UTF-8.");
        } catch (IOException e) {
            throw new ImportCsvException(ImportCsvException.REQUETE_INVALIDE,
                    "Fichier illisible.");
        }

        List<CSVRecord> enregistrements = analyser(texte);

        int indexEnTete = premierEnregistrementNonVide(enregistrements);
        if (indexEnTete < 0) {
            throw new ImportCsvException(ImportCsvException.REQUETE_INVALIDE,
                    "En-tête absent : la première ligne doit contenir les noms des colonnes ("
                            + String.join(", ", colonnesAttendues) + ").");
        }
        List<String> enTete = new ArrayList<>();
        enregistrements.get(indexEnTete).forEach(nom -> enTete.add(nom.strip()));
        controlerEnTete(enTete, colonnesAttendues);

        List<LigneCsv> lignes = lignesDeDonnees(enregistrements, indexEnTete, enTete);
        if (lignes == null) {
            throw new ImportCsvException(ImportCsvException.REQUETE_INVALIDE,
                    "Fichier trop long : au plus " + MAX_LIGNES + " lignes de données par import.");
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

    private static void controlerEnTete(List<String> enTete, List<String> colonnesAttendues) {
        Set<String> vues = new LinkedHashSet<>(enTete);
        Set<String> repetees = repetees(enTete);
        Set<String> inconnues = new LinkedHashSet<>();
        for (String nom : enTete) {
            if (!colonnesAttendues.contains(nom)) {
                inconnues.add(nom.isEmpty() ? SANS_NOM : nom);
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

    // ------------------------------------------------------------------ Lecture commune

    /** Décodage UTF-8 strict : un octet invalide refuse le fichier au lieu d'être remplacé. BOM retiré. */
    private static String decoder(byte[] contenu) throws CharacterCodingException {
        String texte = StandardCharsets.UTF_8.newDecoder()
                .onMalformedInput(CodingErrorAction.REPORT)
                .onUnmappableCharacter(CodingErrorAction.REPORT)
                .decode(ByteBuffer.wrap(contenu))
                .toString();
        return texte.startsWith("﻿") ? texte.substring(1) : texte;
    }

    /** @throws ImportCsvException 400 si une valeur entre guillemets n'est pas fermée */
    private static List<CSVRecord> analyser(String texte) {
        try (CSVParser parser = CSVParser.parse(texte, FORMAT)) {
            return parser.getRecords();
        } catch (IOException | UncheckedIOException | IllegalStateException e) {
            throw new ImportCsvException(ImportCsvException.REQUETE_INVALIDE,
                    "Fichier CSV mal formé : une valeur entre guillemets n'est pas fermée.");
        }
    }

    /** Lignes de données après l'en-tête, lignes vides ignorées ; null au-delà de {@link #MAX_LIGNES}. */
    private static List<LigneCsv> lignesDeDonnees(List<CSVRecord> enregistrements, int indexEnTete, List<String> enTete) {
        List<LigneCsv> lignes = new ArrayList<>();
        for (int i = indexEnTete + 1; i < enregistrements.size(); i++) {
            CSVRecord enregistrement = enregistrements.get(i);
            if (estVide(enregistrement)) {
                continue;
            }
            if (lignes.size() == MAX_LIGNES) {
                return null;
            }
            lignes.add(versLigne(enregistrement, enTete));
        }
        return lignes;
    }

    private static Set<String> repetees(List<String> enTete) {
        Set<String> vues = new LinkedHashSet<>();
        Set<String> repetees = new LinkedHashSet<>();
        for (String nom : enTete) {
            if (!vues.add(nom)) {
                repetees.add(nom.isEmpty() ? SANS_NOM : nom);
            }
        }
        return repetees;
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

    // ------------------------------------------------------------------ Types

    /** Un fichier reçu : son nom d'origine et son contenu, copié en mémoire. */
    public record FichierSource(String nom, byte[] contenu) {
    }

    /**
     * Résultat de la lecture d'un fichier d'un import généralisé.
     *
     * @param nom    nom du fichier (« (sans nom) » s'il n'en a pas)
     * @param table  table détectée par l'en-tête ; null si le fichier est illisible ou l'en-tête inconnu
     * @param lignes lignes de données ; vide si le fichier est illisible
     * @param valide faux si une erreur de fichier a été consignée : ses lignes ne sont pas traitées
     */
    public record FichierLu(String nom, TableImport table, List<LigneCsv> lignes, boolean valide) {
    }

    /** Erreur qui porte sur un fichier entier ; consignée par {@link #lireLot}. */
    private static final class ErreurFichier extends RuntimeException {
        private final transient TableImport table;

        private ErreurFichier(TableImport table, String message) {
            super(message);
            this.table = table;
        }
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
