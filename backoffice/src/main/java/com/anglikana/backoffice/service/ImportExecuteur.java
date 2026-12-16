package com.anglikana.backoffice.service;

import com.anglikana.backoffice.config.ImportAsyncConfig;
import com.anglikana.backoffice.repository.ReferencesImportRepository;
import com.anglikana.backoffice.repository.VerrouImportRepository;
import com.anglikana.backoffice.service.LecteurCsv.FichierLu;
import com.anglikana.backoffice.service.LecteurCsv.FichierSource;

import jakarta.persistence.EntityManager;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.Executor;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Déroulement d'un import généralisé, en <b>tout ou rien</b> :
 * <ol>
 *   <li><b>fichiers</b> : lecture, détection de la table, erreurs de fichier ({@link LecteurCsv#lireLot}) ;</li>
 *   <li><b>valeurs</b> : contrôle de toutes les lignes de tous les fichiers lisibles, même après une
 *       erreur, sans accès à la base, <b>en parallèle</b> : un fichier par tâche du pool
 *       {@link ImportAsyncConfig#EXECUTEUR_IMPORT}, chacune avec son propre collecteur d'erreurs ;</li>
 *   <li><b>références</b> : dans l'ordre des tables, résolution des références (lot, sinon base),
 *       rapprochement des référentiels et doublons avec la base ;</li>
 *   <li><b>écriture</b>, seulement si aucune erreur n'a été trouvée : toutes les tables, dans l'ordre.</li>
 * </ol>
 *
 * <p>Pour un import réel, les étapes 3 et 4 se déroulent dans <b>une seule transaction</b>, après le
 * verrou applicatif ({@link VerrouImportRepository#CLE_IMPORT_DONNEES}) : les doublons sont donc
 * contrôlés sous verrou, et un import concurrent ne peut pas écrire entre ce contrôle et l'écriture.
 * Toute exception pendant l'écriture annule tout.</p>
 */
@Service
public class ImportExecuteur {

    private final Map<TableImport, ImportTableHandler<?>> handlers;
    private final ReferencesImportRepository referencesImportRepository;
    private final VerrouImportRepository verrouImportRepository;
    private final EntityManager entityManager;
    private final TransactionTemplate transactionEcriture;
    private final TransactionTemplate transactionLecture;
    private final Executor executeur;

    public ImportExecuteur(List<ImportTableHandler<?>> handlers,
                           ReferencesImportRepository referencesImportRepository,
                           VerrouImportRepository verrouImportRepository,
                           EntityManager entityManager,
                           PlatformTransactionManager transactionManager,
                           @Qualifier(ImportAsyncConfig.EXECUTEUR_IMPORT) Executor executeur) {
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
        this.verrouImportRepository = verrouImportRepository;
        this.entityManager = entityManager;
        this.transactionEcriture = new TransactionTemplate(transactionManager);
        this.transactionLecture = new TransactionTemplate(transactionManager);
        this.transactionLecture.setReadOnly(true);
        this.executeur = executeur;
    }

    /** Contrôle les fichiers d'un import sans rien écrire (étapes 1 à 3). */
    public ResultatControle controler(List<FichierSource> fichiers) {
        ResultatControle lot = lireEtValider(fichiers);
        return transactionLecture.execute(statut -> resoudre(lot));
    }

    /**
     * Importe les fichiers : contrôle complet, puis écriture de toutes les tables si aucune erreur
     * n'a été trouvée et que ce n'est pas une simulation.
     *
     * @return le contrôle et le nombre de lignes créées par table ; rien n'est écrit dès qu'il y a une erreur
     */
    public ResultatImport importer(List<FichierSource> fichiers, boolean simulation) {
        if (simulation) {
            return new ResultatImport(controler(fichiers), false, Map.of());
        }
        ResultatControle lot = lireEtValider(fichiers);
        return transactionEcriture.execute(statut -> {
            verrouImportRepository.verrouiller(VerrouImportRepository.CLE_IMPORT_DONNEES);
            ResultatControle controle = resoudre(lot);
            if (!controle.erreurs().estVide()) {
                return new ResultatImport(controle, false, Map.of());
            }
            Map<TableImport, Integer> creees = ecrire(controle);
            entityManager.flush();
            return new ResultatImport(controle, true, Collections.unmodifiableMap(creees));
        });
    }

    /** Étapes 1 et 2, sans base ; les fichiers lisibles sont contrôlés en parallèle. */
    ResultatControle lireEtValider(List<FichierSource> fichiers) {
        CollecteurErreursImport erreurs = new CollecteurErreursImport();
        List<FichierLu> lus = LecteurCsv.lireLot(fichiers, erreurs);

        List<CompletableFuture<FichierControle>> controles = new ArrayList<>();
        for (FichierLu lu : lus) {
            if (lu.valide()) {
                controles.add(CompletableFuture.supplyAsync(() -> controlerValeurs(lu), executeur));
            }
        }
        Map<TableImport, List<? extends LigneValidee<?>>> lignes = new EnumMap<>(TableImport.class);
        for (CompletableFuture<FichierControle> controle : controles) {
            FichierControle resultat = attendre(controle);
            lignes.put(resultat.table(), resultat.lignes());
            erreurs.fusionner(resultat.erreurs());
        }
        return new ResultatControle(lus, Collections.unmodifiableMap(lignes), erreurs);
    }

    /** Étape 2 pour un fichier, dans un thread du pool, avec son propre collecteur. */
    private FichierControle controlerValeurs(FichierLu lu) {
        CollecteurErreursImport erreurs = new CollecteurErreursImport();
        List<? extends LigneValidee<?>> lignes = handlers.get(lu.table()).valider(lu, erreurs);
        return new FichierControle(lu.table(), lignes, erreurs);
    }

    private static FichierControle attendre(CompletableFuture<FichierControle> controle) {
        try {
            return controle.join();
        } catch (CompletionException e) {
            if (e.getCause() instanceof RuntimeException cause) {
                throw cause;
            }
            throw e;
        }
    }

    /** Résultat du contrôle des valeurs d'un fichier. */
    private record FichierControle(TableImport table, List<? extends LigneValidee<?>> lignes,
                                   CollecteurErreursImport erreurs) {
    }

    /** Étape 3, en lecture seule, dans la transaction de l'appelant. Complète les erreurs du lot. */
    private ResultatControle resoudre(ResultatControle lot) {
        Set<TableImport> lisibles = EnumSet.noneOf(TableImport.class);
        Set<TableImport> illisibles = EnumSet.noneOf(TableImport.class);
        for (FichierLu lu : lot.fichiers()) {
            if (lu.table() != null) {
                (lu.valide() ? lisibles : illisibles).add(lu.table());
            }
        }
        illisibles.removeAll(lisibles);

        ContexteImport contexte = new ContexteImport(referencesImportRepository, lisibles, illisibles);
        lot.lignes().forEach(contexte::enregistrer);
        for (TableImport table : TableImport.dansLOrdre()) {
            if (lot.lignes().containsKey(table)) {
                resoudre(handlers.get(table), lot.lignes().get(table), contexte, lot.erreurs());
            }
        }
        return lot;
    }

    /** Étape 4 : toutes les tables, dans l'ordre. */
    private Map<TableImport, Integer> ecrire(ResultatControle controle) {
        LiaisonImport liaison = new LiaisonImport(entityManager);
        Map<TableImport, Integer> creees = new EnumMap<>(TableImport.class);
        for (TableImport table : TableImport.dansLOrdre()) {
            if (controle.lignes().containsKey(table)) {
                creees.put(table, ecrire(handlers.get(table), controle.lignes().get(table), liaison));
            }
        }
        return creees;
    }

    @SuppressWarnings("unchecked")
    private static <E> void resoudre(ImportTableHandler<E> handler, List<? extends LigneValidee<?>> lignes,
                                     ContexteImport contexte, CollecteurErreursImport erreurs) {
        handler.resoudre((List<LigneValidee<E>>) lignes, contexte, erreurs);
    }

    @SuppressWarnings("unchecked")
    private static <E> int ecrire(ImportTableHandler<E> handler, List<? extends LigneValidee<?>> lignes,
                                  LiaisonImport liaison) {
        return handler.ecrire((List<LigneValidee<E>>) lignes, liaison);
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

    /**
     * Résultat d'un import.
     *
     * @param ecrit         vrai si les données ont été écrites (aucune erreur, pas une simulation)
     * @param lignesCreees  lignes créées par table (les lignes de référentiel réutilisées ne comptent pas)
     */
    public record ResultatImport(ResultatControle controle, boolean ecrit, Map<TableImport, Integer> lignesCreees) {

        public int totalLignesCreees() {
            return lignesCreees.values().stream().mapToInt(Integer::intValue).sum();
        }
    }
}
