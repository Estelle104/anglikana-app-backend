package com.anglikana.backoffice.service;

import com.anglikana.backoffice.repository.ReferencesImportRepository;
import com.anglikana.backoffice.service.LecteurCsv.FichierLu;
import com.anglikana.backoffice.service.LecteurCsv.FichierSource;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collections;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Déroulement d'un import généralisé. À ce stade (phase 3), contrôle seul, sans écriture :
 * <ol>
 *   <li><b>fichiers</b> : lecture, détection de la table, erreurs de fichier ({@link LecteurCsv#lireLot}) ;</li>
 *   <li><b>valeurs</b> : contrôle de toutes les lignes de tous les fichiers lisibles, même après une
 *       erreur, sans accès à la base ;</li>
 *   <li><b>références</b> : dans l'ordre des tables, résolution des références (lot, sinon base),
 *       rapprochement des référentiels et doublons, en lecture seule.</li>
 * </ol>
 * Le résultat porte toutes les erreurs : à la moindre, rien ne sera écrit.
 */
@Service
public class ImportExecuteur {

    private final Map<TableImport, ImportTableHandler<?>> handlers;
    private final ReferencesImportRepository referencesImportRepository;

    public ImportExecuteur(List<ImportTableHandler<?>> handlers,
                           ReferencesImportRepository referencesImportRepository) {
        this.handlers = handlers.stream()
                .collect(Collectors.toMap(ImportTableHandler::table, Function.identity(),
                        (a, b) -> {
                            throw new IllegalStateException("Deux traitements pour la table " + a.table().getNom());
                        },
                        () -> new EnumMap<>(TableImport.class)));
        if (this.handlers.size() != TableImport.values().length) {
            throw new IllegalStateException("Chaque table de l'import doit avoir son traitement");
        }
        this.referencesImportRepository = referencesImportRepository;
    }

    /** Contrôle les fichiers d'un import sans rien écrire. */
    @Transactional(readOnly = true)
    public ResultatControle controler(List<FichierSource> fichiers) {
        CollecteurErreursImport erreurs = new CollecteurErreursImport();
        List<FichierLu> lus = LecteurCsv.lireLot(fichiers, erreurs);

        Set<TableImport> lisibles = EnumSet.noneOf(TableImport.class);
        Set<TableImport> illisibles = EnumSet.noneOf(TableImport.class);
        for (FichierLu lu : lus) {
            if (lu.table() != null) {
                (lu.valide() ? lisibles : illisibles).add(lu.table());
            }
        }
        illisibles.removeAll(lisibles);

        Map<TableImport, List<? extends LigneValidee<?>>> lignes = new EnumMap<>(TableImport.class);
        for (FichierLu lu : lus) {
            if (lu.valide()) {
                lignes.put(lu.table(), handlers.get(lu.table()).valider(lu, erreurs));
            }
        }

        ContexteImport contexte = new ContexteImport(referencesImportRepository, lisibles, illisibles);
        lignes.forEach(contexte::enregistrer);
        for (TableImport table : TableImport.dansLOrdre()) {
            if (lignes.containsKey(table)) {
                resoudre(handlers.get(table), lignes.get(table), contexte, erreurs);
            }
        }
        return new ResultatControle(lus, Collections.unmodifiableMap(lignes), erreurs);
    }

    @SuppressWarnings("unchecked")
    private static <E> void resoudre(ImportTableHandler<E> handler, List<? extends LigneValidee<?>> lignes,
                                     ContexteImport contexte, CollecteurErreursImport erreurs) {
        handler.resoudre((List<LigneValidee<E>>) lignes, contexte, erreurs);
    }

    /**
     * Résultat du contrôle : les fichiers lus (avec leur table), les lignes contrôlées par table, et
     * toutes les erreurs. Aucune erreur : le lot peut être écrit.
     */
    public record ResultatControle(List<FichierLu> fichiers,
                                   Map<TableImport, List<? extends LigneValidee<?>>> lignes,
                                   CollecteurErreursImport erreurs) {

        /** Nombre total de lignes de données lues dans les fichiers lisibles. */
        public int lignesLues() {
            return fichiers.stream().filter(FichierLu::valide).mapToInt(fichier -> fichier.lignes().size()).sum();
        }
    }
}
