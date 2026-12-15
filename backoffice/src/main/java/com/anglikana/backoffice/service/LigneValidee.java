package com.anglikana.backoffice.service;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Ligne d'un fichier d'import contrôlée : l'entité qu'elle créera (pas encore enregistrée), son id
 * dans le fichier et ses références vers d'autres lignes, d'abord brutes (id lu dans le fichier),
 * puis résolues en {@link Cible}.
 *
 * @param <E> type de l'entité créée
 */
public final class LigneValidee<E> {

    private final String fichier;
    private final TableImport table;
    private final int numero;
    private final Integer idFichier;
    private final E entite;
    private final Map<String, ReferenceBrute> references = new LinkedHashMap<>();
    private final Map<String, Cible> cibles = new LinkedHashMap<>();
    private boolean enErreur;
    private Integer idBaseReutilise;

    public LigneValidee(String fichier, TableImport table, int numero, Integer idFichier, E entite) {
        this.fichier = fichier;
        this.table = table;
        this.numero = numero;
        this.idFichier = idFichier;
        this.entite = entite;
    }

    /** Nom du fichier d'origine. */
    public String getFichier() { return fichier; }

    public TableImport getTable() { return table; }

    /** Numéro de la ligne dans le fichier (en-tête = 1). */
    public int getNumero() { return numero; }

    /** Id de la ligne dans le fichier ; null s'il est vide ou invalide. Il n'est jamais enregistré. */
    public Integer getIdFichier() { return idFichier; }

    /** Entité que la ligne créera ; ses relations sont posées à l'écriture, depuis les cibles. */
    public E getEntite() { return entite; }

    /** Vrai si au moins une erreur a été signalée sur cette ligne. */
    public boolean isEnErreur() { return enErreur; }

    public void signalerErreur() { this.enErreur = true; }

    /**
     * Id d'une ligne déjà en base réutilisée à la place de celle-ci (référentiels : rôle de même
     * niveau, type de ressource de même nom) ; null si la ligne sera créée.
     */
    public Integer getIdBaseReutilise() { return idBaseReutilise; }

    public void reutiliser(Integer idBase) { this.idBaseReutilise = idBase; }

    /** Références lues dans le fichier, par colonne. */
    public Map<String, ReferenceBrute> getReferences() { return Collections.unmodifiableMap(references); }

    public void ajouterReference(String colonne, TableImport table, int id) {
        references.put(colonne, new ReferenceBrute(table, id));
    }

    /** Cible résolue d'une colonne de référence ; null si la colonne est vide ou introuvable. */
    public Cible cible(String colonne) { return cibles.get(colonne); }

    public void resoudre(String colonne, Cible cible) { cibles.put(colonne, cible); }

    /** Référence telle que lue dans le fichier : une table et un id. */
    public record ReferenceBrute(TableImport table, int id) {
    }

    /**
     * Ligne désignée par une référence : une ligne du même import ({@code ligne}) ou une ligne active
     * déjà en base ({@code idBase}). Les deux sont nuls quand le fichier de la table visée est
     * illisible : la référence ne peut pas être vérifiée, et l'import échoue déjà sur ce fichier.
     */
    public record Cible(TableImport table, LigneValidee<?> ligne, Integer idBase) {

        public static Cible dansLeLot(LigneValidee<?> ligne) {
            return new Cible(ligne.getTable(), ligne, null);
        }

        public static Cible enBase(TableImport table, int idBase) {
            return new Cible(table, null, idBase);
        }

        public static Cible nonVerifiable(TableImport table) {
            return new Cible(table, null, null);
        }

        /**
         * Clé de comparaison de la cible pour les doublons : « L » + id du fichier, ou « B » + id en
         * base ; null si la cible n'est pas vérifiable.
         */
        public String cle() {
            if (ligne != null) {
                return "L" + ligne.getIdFichier();
            }
            return idBase != null ? "B" + idBase : null;
        }
    }
}
