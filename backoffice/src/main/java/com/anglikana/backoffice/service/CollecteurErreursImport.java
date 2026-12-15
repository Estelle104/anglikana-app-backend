package com.anglikana.backoffice.service;

import com.anglikana.backoffice.dto.ImportErreurDTO;
import com.anglikana.backoffice.entity.ImportErreur;
import com.anglikana.backoffice.entity.ImportJob;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.SortedSet;
import java.util.TreeSet;

/**
 * Collecte les erreurs d'un import et regroupe les <b>erreurs identiques</b> : même fichier, même
 * colonne, même description. Un fichier très fautif donne ainsi un rapport court : « téléphone
 * invalide, lignes 2-15,17 », enregistré sur une seule ligne de {@code import_erreur}.
 *
 * <p>Une erreur porte sur une ligne du fichier, ou sur le fichier entier (encodage, en-tête…). La
 * description ne contient jamais la valeur fautive.</p>
 *
 * <p>Collecteur non synchronisé : un thread par collecteur, puis {@link #fusionner} pour réunir ceux
 * de plusieurs fichiers contrôlés en parallèle.</p>
 */
public class CollecteurErreursImport {

    /** Nombre maximal de groupes détaillés par {@link #versDTO()} ; le total reste exact au-delà. */
    public static final int MAX_GROUPES = 100;

    private final Map<CleGroupe, Groupe> groupes = new LinkedHashMap<>();
    private int total;

    /**
     * Ajoute une erreur de ligne, sans fichier (import d'un seul fichier).
     *
     * @see #ajouter(String, String, String, String, int)
     */
    public void ajouter(String colonne, String regle, int ligne) {
        ajouter(null, null, colonne, regle, ligne);
    }

    /**
     * Ajoute une erreur de ligne. Une même erreur signalée deux fois sur une même ligne ne compte
     * qu'une fois.
     *
     * @param fichier     nom du fichier reçu
     * @param table       table détectée (nom en base), ou null si inconnue
     * @param colonne     colonne concernée, ou null pour une erreur qui porte sur toute la ligne
     * @param description règle non respectée, sans la valeur fautive
     * @param ligne       numéro de ligne du fichier (en-tête = 1)
     */
    public void ajouter(String fichier, String table, String colonne, String description, int ligne) {
        if (groupe(fichier, table, colonne, description).lignes.add(ligne)) {
            total++;
        }
    }

    /**
     * Ajoute une erreur qui porte sur le fichier entier (extension, encodage, en-tête…). Signalée deux
     * fois, elle ne compte qu'une fois.
     */
    public void ajouterErreurFichier(String fichier, String table, String description) {
        Groupe groupe = groupe(fichier, table, null, description);
        if (!groupe.fichierEntier) {
            groupe.fichierEntier = true;
            total++;
        }
    }

    /** Ajoute au collecteur les erreurs d'un autre (contrôle de plusieurs fichiers en parallèle). */
    public void fusionner(CollecteurErreursImport autre) {
        for (Groupe source : autre.groupes.values()) {
            Groupe cible = groupe(source.cle.fichier, source.table, source.cle.colonne, source.cle.description);
            if (source.fichierEntier && !cible.fichierEntier) {
                cible.fichierEntier = true;
                total++;
            }
            for (Integer ligne : source.lignes) {
                if (cible.lignes.add(ligne)) {
                    total++;
                }
            }
        }
    }

    public boolean estVide() {
        return total == 0;
    }

    /** Nombre total d'erreurs : une par ligne et par règle, une par erreur de fichier. */
    public int getTotal() {
        return total;
    }

    /** Groupes triés (fichier, première ligne), plafonnés à {@link #MAX_GROUPES}. */
    public List<ImportErreurDTO> versDTO() {
        List<ImportErreurDTO> resultat = new ArrayList<>();
        groupesTries().stream()
                .limit(MAX_GROUPES)
                .forEach(groupe -> resultat.add(new ImportErreurDTO(groupe.cle.colonne, groupe.cle.description,
                        groupe.lignesEnPlages(), groupe.occurrences())));
        return resultat;
    }

    /**
     * Une ligne de {@code import_erreur} par groupe, sans plafond, triées (fichier, première ligne).
     * Une erreur sans fichier est enregistrée sous un nom de fichier vide.
     */
    public List<ImportErreur> versEntites(ImportJob job) {
        return groupesTries().stream()
                .map(groupe -> ImportErreur.builder()
                        .job(job)
                        .nomFichier(Objects.toString(groupe.cle.fichier, ""))
                        .tableCible(groupe.table)
                        .colonne(groupe.cle.colonne)
                        .description(groupe.cle.description)
                        .lignes(groupe.lignesEnPlages())
                        .occurrences(groupe.occurrences())
                        .build())
                .toList();
    }

    private Groupe groupe(String fichier, String table, String colonne, String description) {
        CleGroupe cle = new CleGroupe(fichier, colonne, description);
        Groupe groupe = groupes.computeIfAbsent(cle, Groupe::new);
        if (groupe.table == null) {
            groupe.table = table;
        }
        return groupe;
    }

    /** Erreurs de fichier d'abord, puis par première ligne concernée et par colonne. */
    private List<Groupe> groupesTries() {
        return groupes.values().stream()
                .sorted(Comparator.comparing((Groupe groupe) -> Objects.toString(groupe.cle.fichier, ""))
                        .thenComparing(groupe -> groupe.lignes.isEmpty() ? 0 : groupe.lignes.first())
                        .thenComparing(groupe -> Objects.toString(groupe.cle.colonne, "")))
                .toList();
    }

    /** Écrit des numéros triés en plages : {2, 3, 4, 9} → "2-4,9". */
    static String enPlages(SortedSet<Integer> numeros) {
        StringBuilder texte = new StringBuilder();
        Integer debut = null;
        Integer precedent = null;
        for (Integer numero : numeros) {
            if (debut == null) {
                debut = numero;
            } else if (numero != precedent + 1) {
                ajouterPlage(texte, debut, precedent);
                debut = numero;
            }
            precedent = numero;
        }
        if (debut != null) {
            ajouterPlage(texte, debut, precedent);
        }
        return texte.toString();
    }

    private static void ajouterPlage(StringBuilder texte, int debut, int fin) {
        if (!texte.isEmpty()) {
            texte.append(',');
        }
        texte.append(debut);
        if (fin != debut) {
            texte.append('-').append(fin);
        }
    }

    /** Ce qui rend deux erreurs identiques : même fichier, même colonne, même description. */
    private record CleGroupe(String fichier, String colonne, String description) {
    }

    private static final class Groupe {
        private final CleGroupe cle;
        private final SortedSet<Integer> lignes = new TreeSet<>();
        private String table;
        private boolean fichierEntier;

        private Groupe(CleGroupe cle) {
            this.cle = cle;
        }

        /** Plages de lignes ; null pour une erreur qui ne porte que sur le fichier entier. */
        private String lignesEnPlages() {
            return lignes.isEmpty() ? null : enPlages(lignes);
        }

        private int occurrences() {
            return lignes.size() + (fichierEntier ? 1 : 0);
        }
    }
}
