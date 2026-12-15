package com.anglikana.backoffice.service;

import com.anglikana.backoffice.config.ImportAsyncConfig;
import com.anglikana.backoffice.dto.ImportErreurDTO;
import com.anglikana.backoffice.dto.ImportJobDTO;
import com.anglikana.backoffice.dto.PageDTO;
import com.anglikana.backoffice.entity.ImportFichier;
import com.anglikana.backoffice.entity.ImportJob;
import com.anglikana.backoffice.entity.StatutImport;
import com.anglikana.backoffice.entity.Utilisateur;
import com.anglikana.backoffice.mapper.ImportMapper;
import com.anglikana.backoffice.repository.ImportErreurRepository;
import com.anglikana.backoffice.repository.ImportFichierRepository;
import com.anglikana.backoffice.repository.ImportJobRepository;
import com.anglikana.backoffice.repository.UtilisateurRepository;
import com.anglikana.backoffice.service.ImportExecuteur.ResultatImport;
import com.anglikana.backoffice.service.LecteurCsv.FichierLu;
import com.anglikana.backoffice.service.LecteurCsv.FichierSource;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.Executor;
import java.util.concurrent.RejectedExecutionException;
import java.util.stream.Collectors;

/**
 * Jobs de l'import généralisé : création, exécution asynchrone, historisation et consultation.
 *
 * <p>{@link #lancer} contrôle seulement ce qui empêche de créer un job (aucun fichier : 400 ; import
 * déjà actif : 409), copie les fichiers en mémoire (un {@code MultipartFile} n'est plus lisible une
 * fois la requête terminée), enregistre le job {@code EN_ATTENTE} et le confie au pool
 * {@link ImportAsyncConfig#EXECUTEUR_IMPORT}. Toutes les autres erreurs sont historisées dans le job.</p>
 *
 * <p>Le statut, les fichiers et les erreurs sont écrits dans des transactions distinctes de celle des
 * données : ils restent enregistrés quand l'écriture des données est annulée.</p>
 */
@Service
public class ImportService {

    public static final int TAILLE_PAR_DEFAUT = 20;
    public static final int TAILLE_MAX = 100;

    static final String AUCUN_FICHIER = "Aucun fichier : envoyer un ou plusieurs fichiers CSV dans le champ « fichiers ».";
    static final String IMPORT_ACTIF = "Un import est déjà en attente ou en cours : attendre sa fin avant d'en lancer un autre.";
    static final String ECHEC_TECHNIQUE = "Erreur technique pendant l'import : rien n'a été écrit.";
    static final String INTERROMPU = "Import interrompu par un arrêt du serveur : rien n'a été écrit.";
    static final String FILE_PLEINE = "File d'attente des imports pleine : rien n'a été écrit, relancer l'import.";

    private static final List<StatutImport> ACTIFS = List.of(StatutImport.EN_ATTENTE, StatutImport.EN_COURS);
    private static final Logger LOG = LoggerFactory.getLogger(ImportService.class);

    private final ImportExecuteur importExecuteur;
    private final ImportJobRepository importJobRepository;
    private final ImportFichierRepository importFichierRepository;
    private final ImportErreurRepository importErreurRepository;
    private final UtilisateurRepository utilisateurRepository;
    private final Executor executeur;
    private final TransactionTemplate transaction;
    private final TransactionTemplate lecture;

    public ImportService(ImportExecuteur importExecuteur,
                         ImportJobRepository importJobRepository,
                         ImportFichierRepository importFichierRepository,
                         ImportErreurRepository importErreurRepository,
                         UtilisateurRepository utilisateurRepository,
                         @Qualifier(ImportAsyncConfig.EXECUTEUR_IMPORT) Executor executeur,
                         PlatformTransactionManager transactionManager) {
        this.importExecuteur = importExecuteur;
        this.importJobRepository = importJobRepository;
        this.importFichierRepository = importFichierRepository;
        this.importErreurRepository = importErreurRepository;
        this.utilisateurRepository = utilisateurRepository;
        this.executeur = executeur;
        this.transaction = new TransactionTemplate(transactionManager);
        this.lecture = new TransactionTemplate(transactionManager);
        this.lecture.setReadOnly(true);
    }

    // ------------------------------------------------------------------ Lancement et exécution

    /**
     * Crée un job d'import et le lance en arrière-plan.
     *
     * @param fichiers       fichiers reçus ; une partie sans nom ni contenu (champ laissé vide) est ignorée
     * @param simulation     vrai pour seulement contrôler, sans rien écrire
     * @param nomUtilisateur auteur de l'import
     * @return le job créé, EN_ATTENTE
     * @throws ImportCsvException 400 sans aucun fichier ; 409 si un import est déjà en attente ou en cours
     */
    public ImportJobDTO lancer(List<MultipartFile> fichiers, boolean simulation, String nomUtilisateur) {
        List<FichierSource> sources = copier(fichiers);
        if (sources.isEmpty()) {
            throw new ImportCsvException(ImportCsvException.REQUETE_INVALIDE, AUCUN_FICHIER);
        }
        Utilisateur auteur = utilisateurRepository.findByNomUtilisateur(nomUtilisateur)
                .orElseThrow(() -> new IllegalStateException("Utilisateur connecté introuvable"));

        ImportJob job;
        try {
            job = transaction.execute(statut -> {
                if (importJobRepository.existsByStatutIn(ACTIFS)) {
                    throw new ImportCsvException(ImportCsvException.CONFLIT, IMPORT_ACTIF);
                }
                return importJobRepository.saveAndFlush(ImportJob.builder()
                        .utilisateur(auteur)
                        .simulation(simulation)
                        .build());
            });
        } catch (DataIntegrityViolationException e) {
            // Deux demandes simultanées : l'index uk_import_job_actif n'en accepte qu'une.
            throw new ImportCsvException(ImportCsvException.CONFLIT, IMPORT_ACTIF);
        }

        Integer jobId = job.getId();
        try {
            executeur.execute(() -> executer(jobId, sources, simulation));
        } catch (RejectedExecutionException e) {
            terminerEnEchec(jobId, sources, FILE_PLEINE);
        }
        return lecture.execute(statut -> versDTO(importJobRepository.findAvecUtilisateurById(jobId).orElseThrow()));
    }

    /**
     * Exécute un job : contrôle et, s'il n'y a aucune erreur et que ce n'est pas une simulation,
     * écriture en tout ou rien ; puis historisation du résultat. Ne lève jamais d'exception : un échec
     * technique termine le job en ECHOUE.
     */
    void executer(Integer jobId, List<FichierSource> sources, boolean simulation) {
        try {
            transaction.executeWithoutResult(statut -> {
                ImportJob job = importJobRepository.findById(jobId).orElseThrow();
                job.setStatut(StatutImport.EN_COURS);
                job.setDateDebut(LocalDateTime.now());
            });
            ResultatImport resultat = importExecuteur.importer(sources, simulation);
            historiser(jobId, resultat, simulation);
        } catch (RuntimeException e) {
            // Classe seulement : le message d'une exception SQL peut contenir des valeurs des fichiers.
            LOG.error("Import {} : erreur technique ({})", jobId, e.getClass().getName());
            terminerEnEchec(jobId, sources, ECHEC_TECHNIQUE);
        }
    }

    private void historiser(Integer jobId, ResultatImport resultat, boolean simulation) {
        transaction.executeWithoutResult(statut -> {
            ImportJob job = importJobRepository.findById(jobId).orElseThrow();
            CollecteurErreursImport erreurs = resultat.controle().erreurs();
            for (FichierLu lu : resultat.controle().fichiers()) {
                boolean cree = resultat.ecrit() && lu.valide();
                importFichierRepository.save(ImportFichier.builder()
                        .job(job)
                        .nomFichier(lu.nom())
                        .tableCible(lu.table() != null ? lu.table().getNom() : null)
                        .ordre(lu.table() != null ? lu.table().getOrdre() : null)
                        .lignesLues(lu.valide() ? lu.lignes().size() : 0)
                        .lignesCreees(cree ? resultat.lignesCreees().getOrDefault(lu.table(), 0) : 0)
                        .build());
            }
            importErreurRepository.saveAll(erreurs.versEntites(job));

            job.setLignesLues(resultat.controle().lignesLues());
            job.setLignesCreees(resultat.totalLignesCreees());
            job.setNombreErreurs(erreurs.getTotal());
            job.setStatut(erreurs.estVide() ? StatutImport.REUSSI : StatutImport.ECHOUE);
            job.setMessage(bilan(resultat, simulation));
            job.setDateFin(LocalDateTime.now());
        });
    }

    private static String bilan(ResultatImport resultat, boolean simulation) {
        int erreurs = resultat.controle().erreurs().getTotal();
        if (erreurs > 0) {
            return erreurs + " erreur(s) : rien n'a été écrit. Corriger les fichiers et relancer l'import.";
        }
        if (simulation) {
            return "Simulation sans erreur : rien n'a été écrit.";
        }
        return resultat.totalLignesCreees() + " ligne(s) créée(s).";
    }

    /** Termine un job en échec technique, avec les noms des fichiers reçus. */
    private void terminerEnEchec(Integer jobId, List<FichierSource> sources, String message) {
        transaction.executeWithoutResult(statut -> {
            ImportJob job = importJobRepository.findById(jobId).orElseThrow();
            for (FichierSource source : sources) {
                importFichierRepository.save(ImportFichier.builder().job(job).nomFichier(nomFichier(source)).build());
            }
            job.setStatut(StatutImport.ECHOUE);
            job.setMessage(message);
            job.setLignesCreees(0);
            job.setDateFin(LocalDateTime.now());
        });
    }

    /**
     * Au démarrage : les imports restés EN_ATTENTE ou EN_COURS ont été interrompus par l'arrêt du
     * serveur ; leur transaction de données a été annulée par la base. Ils passent en ECHOUE.
     *
     * @return nombre d'imports interrompus
     */
    @EventListener(ApplicationReadyEvent.class)
    public int interrompreLesImportsEnCours() {
        Integer interrompus = transaction.execute(statut -> importJobRepository.interrompre(
                ACTIFS, StatutImport.ECHOUE, INTERROMPU, LocalDateTime.now()));
        return interrompus == null ? 0 : interrompus;
    }

    private static List<FichierSource> copier(List<MultipartFile> fichiers) {
        List<FichierSource> sources = new ArrayList<>();
        if (fichiers == null) {
            return sources;
        }
        for (MultipartFile fichier : fichiers) {
            String nom = fichier.getOriginalFilename();
            if (fichier.isEmpty() && (nom == null || nom.isBlank())) {
                continue;
            }
            try {
                sources.add(new FichierSource(nom, fichier.getBytes()));
            } catch (IOException e) {
                throw new ImportCsvException(ImportCsvException.REQUETE_INVALIDE, "Fichier illisible : " + nomFichier(nom));
            }
        }
        return sources;
    }

    private static String nomFichier(FichierSource source) {
        return nomFichier(source.nom());
    }

    private static String nomFichier(String nom) {
        return nom == null || nom.isBlank() ? LecteurCsv.SANS_NOM : nom.strip();
    }

    // ------------------------------------------------------------------ Consultation

    /**
     * Historique des imports, du plus récent au plus ancien.
     *
     * @param taille taille de page, ramenée à {@link #TAILLE_MAX} au-delà
     * @param statut filtre facultatif
     */
    public PageDTO<ImportJobDTO> lister(int page, int taille, StatutImport statut) {
        return lecture.execute(etat -> {
            PageRequest demande = PageRequest.of(page, Math.min(taille, TAILLE_MAX));
            Page<ImportJob> jobs = statut == null
                    ? importJobRepository.findAllByOrderByDateCreationDescIdDesc(demande)
                    : importJobRepository.findByStatutOrderByDateCreationDescIdDesc(statut, demande);
            Map<Integer, List<ImportFichier>> fichiers = importFichierRepository
                    .findByJobIdInOrderByIdAsc(jobs.map(ImportJob::getId).getContent()).stream()
                    .collect(Collectors.groupingBy(fichier -> fichier.getJob().getId()));
            List<ImportJobDTO> elements = jobs.getContent().stream()
                    .map(job -> ImportMapper.toDTO(job, fichiers.getOrDefault(job.getId(), List.of())))
                    .toList();
            return new PageDTO<>(elements, page, demande.getPageSize(), jobs.getTotalElements(), jobs.getTotalPages());
        });
    }

    /** Un import, avec ses fichiers ; vide s'il n'existe pas. */
    public Optional<ImportJobDTO> trouver(Integer id) {
        return lecture.execute(statut -> importJobRepository.findAvecUtilisateurById(id).map(this::versDTO));
    }

    /**
     * Erreurs d'un import, page par page, triées par fichier puis par première ligne concernée.
     *
     * @return vide si l'import n'existe pas
     */
    public Optional<PageDTO<ImportErreurDTO>> erreurs(Integer id, int page, int taille) {
        return lecture.execute(statut -> {
            if (!importJobRepository.existsById(id)) {
                return Optional.empty();
            }
            PageRequest demande = PageRequest.of(page, Math.min(taille, TAILLE_MAX));
            Page<ImportErreurDTO> erreurs = importErreurRepository.findByJobIdOrderByIdAsc(id, demande)
                    .map(ImportMapper::toDTO);
            return Optional.of(new PageDTO<>(erreurs.getContent(), page, demande.getPageSize(),
                    erreurs.getTotalElements(), erreurs.getTotalPages()));
        });
    }

    private ImportJobDTO versDTO(ImportJob job) {
        return ImportMapper.toDTO(job, importFichierRepository.findByJobIdInOrderByIdAsc(List.of(job.getId())));
    }
}
