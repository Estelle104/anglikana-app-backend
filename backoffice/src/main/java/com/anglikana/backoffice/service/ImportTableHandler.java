package com.anglikana.backoffice.service;

import com.anglikana.backoffice.service.LecteurCsv.FichierLu;
import com.anglikana.backoffice.service.LecteurCsv.LigneCsv;
import com.anglikana.backoffice.service.LigneValidee.Cible;
import com.anglikana.backoffice.service.LigneValidee.ReferenceBrute;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Traitement d'une table de l'import généralisé : deux phases de contrôle sans écriture, puis
 * l'écriture ({@link #ecrire}) si le lot entier est sans erreur :
 * <ol>
 *   <li>{@link #valider} (« valeurs », sans base) : chaque ligne est contrôlée colonne par colonne,
 *       ainsi que l'id et le format des références ; l'entité à créer est construite ;</li>
 *   <li>{@link #resoudre} (« références », lecture seule) : chaque référence est résolue dans le lot
 *       ou en base ({@link ContexteImport}), les référentiels sont rapprochés de la base, puis les
 *       doublons de clé métier sont recherchés dans le fichier et parmi les lignes actives en base.</li>
 * </ol>
 * Toutes les lignes sont contrôlées, même après une erreur. Une sous-classe par table fournit les
 * règles propres à ses colonnes.
 *
 * @param <E> entité créée par chaque ligne
 */
public abstract class ImportTableHandler<E> {

    static final String NOMBRE_DE_CHAMPS = "Nombre de champs différent de celui de l'en-tête (%d colonnes)";
    static final String ID_EN_DOUBLE = "Identifiant en double dans le fichier";
    static final String DOUBLON_FICHIER = "Doublon dans le fichier";
    static final String DOUBLON_BASE = "Déjà présent en base (l'import ne modifie pas les données existantes)";

    /** Table traitée. */
    public abstract TableImport table();

    /**
     * Contrôle les colonnes propres à la table d'une ligne au bon nombre de champs, hors id et
     * références (contrôlés par la classe de base), et construit l'entité à créer.
     */
    protected abstract E construire(ControleLigne controle);

    /**
     * Clés métier de la ligne : il suffit qu'une seule soit partagée par deux lignes, ou par la ligne
     * et une ligne active en base, pour qu'il y ait doublon. Une clé dépendant d'une référence non
     * résolue est omise.
     */
    protected abstract List<CleDoublon> cles(LigneValidee<E> ligne);

    /** Clés métier des lignes actives déjà en base. */
    protected abstract Set<CleDoublon> clesEnBase();

    /**
     * Pose sur l'entité de la ligne ses relations, à partir des cibles résolues (parents, responsable,
     * rôle…), juste avant son enregistrement.
     */
    protected abstract void lier(LigneValidee<E> ligne, LiaisonImport liaison);

    /**
     * Complète une ligne après son contrôle de valeurs : références dont la table dépend d'une autre
     * colonne (photo), contrôles croisés entre colonnes. Ne fait rien par défaut.
     */
    protected void completer(ControleLigne controle, LigneValidee<E> ligne) {
    }

    /**
     * Contrôles qui demandent les références résolues (le nom de rôle du clergé…), avant la
     * recherche des doublons. Ne fait rien par défaut.
     */
    protected void apresResolution(List<LigneValidee<E>> lignes, CollecteurErreursImport erreurs) {
    }

    /**
     * Référentiels seulement : id de la ligne de même clé métier déjà en base, à réutiliser au lieu
     * de créer la ligne ; null pour créer. Peut consigner une erreur (clé partagée mais incompatible).
     * Les autres tables renvoient toujours null.
     */
    protected Integer existantAReutiliser(LigneValidee<E> ligne, CollecteurErreursImport erreurs) {
        return null;
    }

    // ------------------------------------------------------------------ Phase « valeurs »

    /** Contrôle toutes les lignes d'un fichier lisible de la table, sans accès à la base. */
    public final List<LigneValidee<E>> valider(FichierLu fichier, CollecteurErreursImport erreurs) {
        List<LigneValidee<E>> lignes = new ArrayList<>();
        Map<Integer, List<LigneValidee<E>>> parId = new LinkedHashMap<>();
        for (LigneCsv ligneCsv : fichier.lignes()) {
            ControleLigne controle = new ControleLigne(fichier.nom(), table(), ligneCsv, erreurs);
            if (!ligneCsv.isChampsConformes()) {
                controle.erreur(null, String.format(NOMBRE_DE_CHAMPS, table().getColonnes().size()));
                continue;
            }
            Integer id = controle.entierPositif("id", table().isIdObligatoire());
            LigneValidee<E> ligne = new LigneValidee<>(fichier.nom(), table(), ligneCsv.getNumero(), id,
                    construire(controle));
            for (TableImport.Reference reference : table().getReferences()) {
                Integer cible = controle.entierPositif(reference.colonne(), reference.obligatoire());
                if (cible != null) {
                    ligne.ajouterReference(reference.colonne(), reference.table(), cible);
                }
            }
            completer(controle, ligne);
            if (controle.aDesErreurs()) {
                ligne.signalerErreur();
            }
            if (id != null) {
                parId.computeIfAbsent(id, k -> new ArrayList<>()).add(ligne);
            }
            lignes.add(ligne);
        }
        parId.values().stream()
                .filter(memeId -> memeId.size() > 1)
                .flatMap(List::stream)
                .forEach(ligne -> signaler(erreurs, ligne, "id", ID_EN_DOUBLE));
        return lignes;
    }

    // ------------------------------------------------------------------ Phase « références »

    /**
     * Résout les références des lignes, rapproche les référentiels de la base et recherche les
     * doublons. Lecture seule ; à appeler dans l'ordre des tables, quand les lignes de toutes les
     * tables du lot sont enregistrées dans le contexte.
     */
    public final void resoudre(List<LigneValidee<E>> lignes, ContexteImport contexte, CollecteurErreursImport erreurs) {
        for (LigneValidee<E> ligne : lignes) {
            for (Map.Entry<String, ReferenceBrute> reference : ligne.getReferences().entrySet()) {
                ReferenceBrute brute = reference.getValue();
                Cible cible = contexte.resoudre(brute.table(), brute.id());
                if (cible == null) {
                    signaler(erreurs, ligne, reference.getKey(), contexte.messageIntrouvable(brute.table()));
                } else {
                    ligne.resoudre(reference.getKey(), cible);
                }
            }
        }
        apresResolution(lignes, erreurs);
        if (table().isReferentiel()) {
            for (LigneValidee<E> ligne : lignes) {
                if (!ligne.isEnErreur()) {
                    ligne.reutiliser(existantAReutiliser(ligne, erreurs));
                }
            }
        }
        signalerDoublons(lignes, erreurs);
    }

    private void signalerDoublons(List<LigneValidee<E>> lignes, CollecteurErreursImport erreurs) {
        Map<CleDoublon, List<LigneValidee<E>>> parCle = new LinkedHashMap<>();
        for (LigneValidee<E> ligne : lignes) {
            for (CleDoublon cle : cles(ligne)) {
                parCle.computeIfAbsent(cle, k -> new ArrayList<>()).add(ligne);
            }
        }
        parCle.forEach((cle, memeCle) -> {
            if (memeCle.size() > 1) {
                memeCle.forEach(ligne -> signaler(erreurs, ligne, cle.colonnes(), DOUBLON_FICHIER));
            }
        });

        // Un référentiel réutilise la ligne de même clé en base : ce n'est pas un doublon.
        if (table().isReferentiel() || parCle.isEmpty()) {
            return;
        }
        Set<CleDoublon> enBase = new HashSet<>(clesEnBase());
        parCle.forEach((cle, memeCle) -> {
            if (enBase.contains(cle)) {
                memeCle.forEach(ligne -> signaler(erreurs, ligne, cle.colonnes(), DOUBLON_BASE));
            }
        });
    }

    // ------------------------------------------------------------------ Écriture

    /**
     * Enregistre les entités des lignes, sauf celles qui réutilisent une ligne de la base
     * (référentiels). À appeler dans l'ordre des tables, dans la transaction de l'import, pour un lot
     * sans aucune erreur.
     *
     * @return nombre de lignes créées
     */
    public final int ecrire(List<LigneValidee<E>> lignes, LiaisonImport liaison) {
        int creees = 0;
        for (LigneValidee<E> ligne : lignes) {
            if (ligne.getIdBaseReutilise() != null) {
                continue;
            }
            lier(ligne, liaison);
            liaison.enregistrer(ligne.getEntite());
            creees++;
        }
        return creees;
    }

    /** Consigne une erreur sur une ligne déjà contrôlée. */
    protected static void signaler(CollecteurErreursImport erreurs, LigneValidee<?> ligne, String colonne,
                                   String description) {
        ligne.signalerErreur();
        erreurs.ajouter(ligne.getFichier(), ligne.getTable().getNom(), colonne, description, ligne.getNumero());
    }

    /** Clé de la cible d'une référence (« L12 », « B3 ») ; null si non résolue ou non vérifiable. */
    protected static String cleCible(LigneValidee<?> ligne, String colonne) {
        Cible cible = ligne.cible(colonne);
        return cible != null ? cible.cle() : null;
    }

    /**
     * Clé métier : les colonnes concernées (pour le message) et une valeur de comparaison normalisée.
     */
    public record CleDoublon(String colonnes, String valeur) {
    }
}
