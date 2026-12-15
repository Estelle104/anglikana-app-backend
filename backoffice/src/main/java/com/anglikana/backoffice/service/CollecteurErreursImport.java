package com.anglikana.backoffice.service;

import com.anglikana.backoffice.dto.ImportErreurDTO;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.SortedSet;
import java.util.TreeSet;

/**
 * Collecte les erreurs d'un import ligne par ligne et les regroupe par (colonne, règle), pour qu'un
 * fichier très fautif donne un rapport court : « téléphone invalide, lignes 2-15,17 ».
 */
public class CollecteurErreursImport {

    /** Nombre maximal de groupes détaillés dans le rapport ; le total reste exact au-delà. */
    public static final int MAX_GROUPES = 100;

    private final Map<String, Groupe> groupes = new LinkedHashMap<>();
    private int total;

    /**
     * Ajoute une erreur. Une même (colonne, règle) signalée deux fois sur une même ligne ne compte
     * qu'une fois.
     *
     * @param colonne colonne concernée, ou null pour une erreur qui porte sur toute la ligne
     * @param regle   règle non respectée, sans la valeur fautive
     * @param ligne   numéro de ligne du fichier (en-tête = 1)
     */
    public void ajouter(String colonne, String regle, int ligne) {
        String cle = colonne + "\u0000" + regle;
        Groupe groupe = groupes.computeIfAbsent(cle, k -> new Groupe(colonne, regle));
        if (groupe.lignes.add(ligne)) {
            total++;
        }
    }

    public boolean estVide() {
        return total == 0;
    }

    /** Nombre total d'erreurs (une par ligne et par règle). */
    public int getTotal() {
        return total;
    }

    /** Groupes triés par première ligne concernée, plafonnés à {@link #MAX_GROUPES}. */
    public List<ImportErreurDTO> versDTO() {
        List<ImportErreurDTO> resultat = new ArrayList<>();
        groupes.values().stream()
                .sorted(Comparator.comparing((Groupe groupe) -> groupe.lignes.first())
                        .thenComparing(groupe -> Objects.toString(groupe.colonne, "")))
                .limit(MAX_GROUPES)
                .forEach(groupe -> resultat.add(new ImportErreurDTO(groupe.colonne, groupe.regle,
                        enPlages(groupe.lignes), groupe.lignes.size())));
        return resultat;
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

    private static final class Groupe {
        private final String colonne;
        private final String regle;
        private final SortedSet<Integer> lignes = new TreeSet<>();

        private Groupe(String colonne, String regle) {
            this.colonne = colonne;
            this.regle = regle;
        }
    }
}
