# Import généralisé : jobs, endpoints et historique

## Vue d'ensemble

Ce fichier couvre l'exécution de l'import généralisé : l'**endpoint unique** `POST /api/imports`, le
**job asynchrone** qui exécute l'import en arrière-plan, l'**historique** de chaque import (job,
fichiers reçus, erreurs) et sa consultation par l'API.

Le traitement lui-même relève de [module-import.md](module-import.md) : mapping fichier → table,
lecture, contrôle des valeurs et des références, règles par table, écriture en tout ou rien
(`ImportExecuteur`).

Déroulement :

1. `POST /api/imports` reçoit les fichiers. Il refuse seulement ce qui empêche de créer un job (aucun
   fichier, ou un import déjà actif), copie les fichiers en mémoire, enregistre le job `EN_ATTENTE`
   et répond `202` avec l'URL de suivi.
2. Un thread du pool `importExecutor` passe le job `EN_COURS` et appelle `ImportExecuteur.importer`.
3. Le résultat est historisé : fichiers et table détectée, erreurs regroupées, compteurs, bilan. Le job
   passe à `REUSSI` (aucune erreur, données écrites ou simulation) ou `ECHOUE` (au moins une erreur,
   rien d'écrit).
4. Le client suit le job par `GET /api/imports/{id}` (en-tête `Retry-After` tant qu'il n'est pas
   terminé), puis consulte ses erreurs par `GET /api/imports/{id}/erreurs`.

## Structure / composants

**Tables techniques** : `database/003-technique.sql`, idempotent (`IF NOT EXISTS`), exécuté après
`002-table.sql` ([generalite.md](generalite.md)).

| Table | Contenu |
|---|---|
| `import_job` | Une action d'import, simulation comprise : `statut` (`EN_ATTENTE`, `EN_COURS`, `REUSSI`, `ECHOUE`), `simulation`, `utilisateur_id` (auteur), `date_creation`, `date_debut`, `date_fin`, `lignes_lues`, `lignes_creees`, `nombre_erreurs`, `message` (bilan ou cause d'un échec) |
| `import_fichier` | Un fichier reçu : `job_id` (`ON DELETE CASCADE`), `nom_fichier`, `table_cible` (null si l'en-tête n'est pas reconnu), `ordre`, `lignes_lues`, `lignes_creees` |
| `import_erreur` | Une erreur : `job_id` (`ON DELETE CASCADE`), `nom_fichier`, `table_cible`, `colonne` (null : toute la ligne ou tout le fichier), `description`, `lignes` (plages `2-4,9` ; null : tout le fichier), `occurrences` |

Contraintes :

- `uk_import_job_actif` : index unique partiel, un seul job `EN_ATTENTE` ou `EN_COURS` à la fois ;
- `uk_import_erreur` : `UNIQUE NULLS NOT DISTINCT (job_id, nom_fichier, colonne, description)`, une
  seule ligne par erreur identique, même sans colonne (PostgreSQL 15 ou plus).

**Entités et repositories** : `entity/ImportJob`, `ImportFichier`, `ImportErreur` et l'enum
`entity/StatutImport` (`estActif()`).

- `ImportJobRepository` :
  - `existsByStatutIn` ;
  - historique trié `date_creation DESC, id DESC`, avec ou sans filtre de statut, l'auteur chargé
    par `@EntityGraph` ;
  - `findAvecUtilisateurById` ;
  - `interrompre(actifs, echec, message, maintenant)` (`@Modifying`).
- `ImportFichierRepository.findByJobIdInOrderByIdAsc` : fichiers d'une page de jobs en une requête.
- `ImportErreurRepository.findByJobIdOrderByIdAsc(jobId, pageable)` : les erreurs dans leur ordre
  d'enregistrement, soit par fichier puis par première ligne.

**`config/ImportAsyncConfig`** : bean `ThreadPoolTaskExecutor` `importExecutor` (`EXECUTEUR_IMPORT`).

- 4 threads, file de 20 tâches, préfixe `import-` ;
- `CallerRunsPolicy` : au-delà de la file, la tâche s'exécute dans le thread qui la soumet au lieu
  d'être refusée ;
- arrêt avec 30 secondes d'attente pour les tâches en cours.

Un thread exécute le job. Les autres contrôlent en parallèle les valeurs des fichiers, une tâche par
fichier, dans `ImportExecuteur` ([module-import.md](module-import.md)).

**`service/ImportService`** :

- `lancer(fichiers, simulation, nomUtilisateur)` :
  - ignore une partie multipart sans nom ni contenu (champ laissé vide) ;
  - `ImportCsvException` `400` si aucun fichier ne reste, ou si un fichier est illisible ;
  - copie les octets (un `MultipartFile` n'est plus lisible une fois la requête terminée) ;
  - dans une transaction : `409` si un import est actif, sinon enregistrement du job `EN_ATTENTE`.
    Une `DataIntegrityViolationException` (deux demandes simultanées refusées par
    `uk_import_job_actif`) devient aussi `409` ;
  - soumet `executer` au pool et renvoie le job.
- `executer(jobId, sources, simulation)` (thread du pool) :
  - passe le job `EN_COURS` (`date_debut`), appelle `ImportExecuteur.importer`, puis historise ;
  - sur exception, termine le job `ECHOUE` avec un message générique et les noms des fichiers reçus ;
  - ne lève jamais d'exception.
- Historisation, dans une transaction distincte de celle des données :
  - un `import_fichier` par fichier reçu (table, ordre, lignes lues, lignes créées si les données
    ont été écrites) ;
  - les erreurs (`CollecteurErreursImport.versEntites`) ;
  - les compteurs, le statut et le bilan (`message`) : « N erreur(s) : rien n'a été écrit… »,
    « Simulation sans erreur : rien n'a été écrit. » ou « N ligne(s) créée(s). ».
- `interrompreLesImportsEnCours()` (`@EventListener(ApplicationReadyEvent)`) : au démarrage, les jobs
  restés `EN_ATTENTE` ou `EN_COURS` passent à `ECHOUE`, avec le message « Import interrompu par un
  arrêt du serveur ». Leur transaction de données a déjà été annulée par la base.
- Consultation, en lecture seule :
  - `lister(page, taille, statut)` : taille ramenée à `TAILLE_MAX` (100) ;
  - `trouver(id)` ;
  - `erreurs(id, page, taille)` : `Optional` vide si l'import n'existe pas.

**`controller/ImportController`** (`/api/imports`, `@Tag` « Imports »). Toutes les routes portent
`@LevelRequired(1)` et `@SecurityRequirement`.

| Verbe | Route | Réponses |
|---|---|---|
| `POST` | `/api/imports` (multipart : `fichiers` = liste, `simulation`) | `202` `ImportJobDTO` + `Location: /api/imports/{id}` ; `400` texte (aucun fichier ou fichier illisible) ; `403` ; `409` texte (import en cours) ; `413` texte |
| `GET` | `/api/imports?page&taille&statut` | `200` `PageDTO<ImportJobDTO>`, du plus récent au plus ancien, avec les fichiers ; `400` texte (page négative, taille inférieure à 1, statut inconnu) ; `403` |
| `GET` | `/api/imports/{id}` | `200` `ImportJobDTO`, avec `Retry-After: 2` si le job est actif ; un job `ECHOUE` répond aussi `200` (R-ASY-02) ; `403` ; `404` |
| `GET` | `/api/imports/{id}/erreurs?page&taille` | `200` `PageDTO<ImportErreurDTO>` ; `400` texte (pagination) ; `403` ; `404` |

`controller/ImportCsvExceptionHandler` (`@RestControllerAdvice`) renvoie le `413` texte d'un envoi
au-delà des limites multipart, qui sont de 2 Mo par fichier et 25 Mo par requête
([generalite.md](generalite.md)).

**DTO et mapper** :

- `ImportJobDTO` : id, statut, simulation, auteur, dates, compteurs, message, fichiers ;
- `ImportFichierDTO` : nomFichier, table, ordre, lignesLues, lignesCreees ;
- `ImportErreurDTO` : nomFichier, table, colonne, description, lignes, occurrences ;
- `PageDTO<T>` : elements, page, taille, totalElements, totalPages ;
- `mapper/ImportMapper` (statique) convertit ces entités en DTO.

`ImportCsvException` porte les refus `400` et `409` de `lancer`.

## Décisions techniques et raisons

- **Endpoint unique et job asynchrone** (règle R-ASY-01) : un import complet dépasse le temps
  raisonnable d'une requête. La réponse `202` porte `Location`, et le suivi donne `Retry-After`
  (R-ASY-03).
- **Seuls deux refus sont synchrones** (aucun fichier, import actif) : toute autre erreur (fichier,
  valeur, référence, doublon) est **historisée** et consultable par l'API. Chaque tentative laisse donc
  une trace complète.
- **Statuts en français, alignés sur R-ASY-02** : `EN_ATTENTE` / `EN_COURS` / `REUSSI` / `ECHOUE`
  correspondent à `pending` / `running` / `succeeded` / `failed`. Un job en échec répond `200`, car la
  consultation a réussi ; l'échec est porté par `statut`, `message` et les erreurs.
- **Un seul import actif, garanti par la base** (`uk_import_job_actif`), en plus du contrôle
  applicatif qui donne un message clair : deux demandes simultanées ne peuvent pas passer toutes les
  deux.
- **Erreurs identiques sur une seule ligne**, et jamais la valeur fautive (données personnelles) : le
  rapport reste court, et l'unicité est garantie par la base.
- **Tables techniques dans `003-technique.sql`**, séparées des tables métier de `002-table.sql`
  (choix de l'utilisateur).
- **Historique dans des transactions distinctes de celle des données** : il reste en base quand
  l'écriture des données est annulée.
- **Fichiers copiés en mémoire dans la requête**, jamais stockés sur disque : `file-size-threshold`
  égal à la taille maximale de la requête.
- **Contrôle des valeurs en parallèle** (une tâche par fichier, un collecteur d'erreurs par tâche,
  réunis ensuite) ; références et écriture restent séquentielles, dans l'ordre des tables.
- **Reprise au démarrage** : un job laissé actif par un arrêt du serveur est terminé en `ECHOUE`,
  sinon l'index `uk_import_job_actif` bloquerait tout nouvel import.
- **Journal d'un échec technique réduit au nom de la classe d'exception** : le message d'une exception
  SQL peut contenir des valeurs des fichiers. C'est le premier `Logger` du projet
  ([conventions-code.md](conventions-code.md)).
- **Pagination** : `page` à partir de 0, `taille` 20 par défaut, ramenée à 100 au-delà (troncature,
  R-COL-02). Ordre total `date_creation DESC, id DESC` (R-COL-03). Les paramètres inconnus sont
  ignorés ; un `statut` inconnu donne `400` (R-COL-09).
- **Import du clergé seul retiré** (`POST /api/clerges/imports`, `ClergeImportService`,
  `ImportRapportDTO`) : ses règles sont reprises par `ClergeImportHandler`
  ([module-import.md](module-import.md)).

## État actuel connu

- Livré le 2026-12-15 (phase 5) : endpoint unique, job asynchrone, historique, consultation, reprise
  au démarrage. Swagger complet sur les 4 routes.
- Vérifié de bout en bout le 2026-12-15 : application démarrée sur une base neuve, les 11 fichiers de
  `data/` envoyés en simulation.
  - Doyen : `403` ; aucun fichier : `400` ;
  - envoi : `202` et `Location` ; second envoi pendant l'exécution : `409` ;
  - `Retry-After: 2` pendant l'exécution, puis `ECHOUE` : 439 lignes lues, 22 erreurs, 8 lignes
    d'erreurs (le rapport de [module-import.md](module-import.md)) ;
  - taille 999 ramenée à 100 ; statut inconnu : `400` ;
  - rien n'a été écrit.
- Tests : `ImportControllerTest` (14), `ImportServicePostgisIntegrationTest` (5, vrais threads) et
  `ImportHistoriquePostgisIntegrationTest` (5) ([tests.md](tests.md)).

## Écarts connus avec le code / dette identifiée

- **Pas d'annulation ni de rétention** des jobs (R-ASY-04, recommandée mais facultative) :
  l'historique n'est jamais purgé, et un job en cours ne peut pas être arrêté.
- **Pas d'`Idempotency-Key`** (R-ASY-04) : le refus `409` d'un second import actif en tient lieu.
- **Pas de lien vers la page suivante** dans les listes paginées (R-COL-05, recommandée) : seuls
  `page`, `taille`, `totalElements` et `totalPages` sont renvoyés.
- Déclarer `importExecutor` retire l'exécuteur par défaut de Spring Boot (`applicationTaskExecutor`) ;
  l'application ne l'utilise pas.

## Dernière mise à jour

2026-12-15 — Création du fichier (découpage de [module-import.md](module-import.md)) : phase 5, endpoint unique `POST /api/imports`, job asynchrone, historique et consultation, reprise au démarrage, retrait de l'import du clergé seul.
