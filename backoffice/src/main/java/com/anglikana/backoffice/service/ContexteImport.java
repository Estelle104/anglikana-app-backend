package com.anglikana.backoffice.service;

import com.anglikana.backoffice.repository.ReferencesImportRepository;
import com.anglikana.backoffice.service.LigneValidee.Cible;

import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Contexte d'un import généralisé : les tables présentes dans le lot et leurs lignes, indexées par
 * leur id dans le fichier, pour résoudre les références.
 *
 * <p><b>Règle de résolution</b> d'une référence (table, id) :</p>
 * <ul>
 *   <li>le fichier de la table visée est dans le lot : l'id est celui <b>du fichier</b> ; la ligne doit
 *       y figurer. Si elle réutilise une ligne de la base (référentiel), la cible est cette ligne ;</li>
 *   <li>le fichier est dans le lot mais illisible : la référence n'est pas vérifiable (l'import échoue
 *       déjà sur ce fichier) ;</li>
 *   <li>sinon, l'id est celui d'une <b>ligne active en base</b>.</li>
 * </ul>
 */
public class ContexteImport {

    static final String INTROUVABLE_DANS_LE_LOT = "Introuvable dans le fichier de la table %s (aucune ligne de même id)";
    static final String INTROUVABLE_EN_BASE = "Introuvable en base parmi les lignes actives de la table %s "
            + "(fichier de cette table absent de l'import)";

    private final ReferencesImportRepository referencesImportRepository;
    private final Set<TableImport> tablesLisibles;
    private final Set<TableImport> tablesIllisibles;
    private final Map<TableImport, Map<Integer, LigneValidee<?>>> lignesParId = new EnumMap<>(TableImport.class);
    private final Map<TableImport, Set<Integer>> idsEnBase = new EnumMap<>(TableImport.class);

    /**
     * @param tablesLisibles   tables dont un fichier du lot a été lu
     * @param tablesIllisibles tables reconnues dont le fichier n'a pas pu être lu (trop long…)
     */
    public ContexteImport(ReferencesImportRepository referencesImportRepository,
                          Set<TableImport> tablesLisibles,
                          Set<TableImport> tablesIllisibles) {
        this.referencesImportRepository = referencesImportRepository;
        this.tablesLisibles = tablesLisibles;
        this.tablesIllisibles = tablesIllisibles;
    }

    /** Indexe les lignes d'une table par leur id de fichier (la première en cas d'id répété). */
    public void enregistrer(TableImport table, List<? extends LigneValidee<?>> lignes) {
        Map<Integer, LigneValidee<?>> index = lignesParId.computeIfAbsent(table, t -> new HashMap<>());
        for (LigneValidee<?> ligne : lignes) {
            if (ligne.getIdFichier() != null) {
                index.putIfAbsent(ligne.getIdFichier(), ligne);
            }
        }
    }

    /** Vrai si le fichier de la table fait partie du lot (lisible ou non). */
    public boolean estDansLeLot(TableImport table) {
        return tablesLisibles.contains(table) || tablesIllisibles.contains(table);
    }

    /**
     * Résout une référence selon la règle de la classe.
     *
     * @return la cible, ou null si la ligne visée est introuvable
     */
    public Cible resoudre(TableImport table, int id) {
        if (tablesLisibles.contains(table)) {
            LigneValidee<?> ligne = lignesParId.getOrDefault(table, Map.of()).get(id);
            if (ligne == null) {
                return null;
            }
            return ligne.getIdBaseReutilise() != null
                    ? Cible.enBase(table, ligne.getIdBaseReutilise())
                    : Cible.dansLeLot(ligne);
        }
        if (tablesIllisibles.contains(table)) {
            return Cible.nonVerifiable(table);
        }
        return idsEnBase.computeIfAbsent(table, referencesImportRepository::idsActifs).contains(id)
                ? Cible.enBase(table, id)
                : null;
    }

    /** Message d'une référence introuvable, selon que la table visée est dans le lot ou non. */
    public String messageIntrouvable(TableImport table) {
        return String.format(estDansLeLot(table) ? INTROUVABLE_DANS_LE_LOT : INTROUVABLE_EN_BASE, table.getNom());
    }
}
