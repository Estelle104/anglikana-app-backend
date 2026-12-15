# Import généralisé des données

## Vue d'ensemble

L'import généralisé (sprint 4) charge en une seule fois les données de toute l'application à partir de
fichiers CSV : un fichier par table, de `role` à `photo`. Il remplacera l'import du clergé seul
(`POST /api/clerges/imports`, [module-clerge.md](module-clerge.md)), qui reste en service jusqu'à la
fin de la mise en place.

Principes retenus :

- **un endpoint unique**, multi-fichiers, qui lance un **job asynchrone**, suivi par des routes de
  consultation ;
- **table détectée par l'en-tête** de chaque fichier, et **ordre de traitement** fixe, du référentiel
  aux tables feuilles ;
- **tout ou rien** : toutes les lignes de tous les fichiers sont contrôlées, et à la moindre erreur rien
  n'est écrit ;
- **historisation** de chaque import (simulations comprises), des fichiers reçus et des erreurs.

La mise en place se fait en 5 phases, validées une à une :

| Phase | Contenu | État |
|---|---|---|
| 1 | Inversion des niveaux : 1 = Évêque ([securite-authentification.md](securite-authentification.md)) | livrée le 2026-12-15 |
| 2 | Tables techniques, lecture des fichiers, mapping fichier → table | livrée le 2026-12-15 |
| 3 | Contrôle des valeurs et des références, sans écriture | livrée le 2026-12-15 |
| 4 | Écriture en tout ou rien | livrée le 2026-12-15 |
| 5 | Job asynchrone, endpoint unique, retrait de l'import du clergé | à faire |

## Structure / composants

**Tables techniques** : `database/003-technique.sql`, idempotent (`IF NOT EXISTS`), exécuté après
`002-table.sql` ([generalite.md](generalite.md)).

| Table | Contenu |
|---|---|
| `import_job` | Une action d'import : `statut` (`EN_ATTENTE`, `EN_COURS`, `REUSSI`, `ECHOUE`), `simulation`, `utilisateur_id` (auteur), `date_creation`, `date_debut`, `date_fin`, `lignes_lues`, `lignes_creees`, `nombre_erreurs`, `message` (erreur technique) |
| `import_fichier` | Un fichier reçu : `job_id` (`ON DELETE CASCADE`), `nom_fichier`, `table_cible` (null si l'en-tête n'est pas reconnu), `ordre`, `lignes_lues`, `lignes_creees` |
| `import_erreur` | Une erreur : `job_id` (`ON DELETE CASCADE`), `nom_fichier`, `table_cible`, `colonne` (null : toute la ligne ou tout le fichier), `description`, `lignes` (plages `2-4,9` ; null : tout le fichier), `occurrences` |

Contraintes :

- `uk_import_job_actif` : index unique partiel, un seul job `EN_ATTENTE` ou `EN_COURS` à la fois ;
- `uk_import_erreur` : `UNIQUE NULLS NOT DISTINCT (job_id, nom_fichier, colonne, description)`, une
  seule ligne par erreur identique, même sans colonne (PostgreSQL 15 ou plus).

**Entités et repositories** : `entity/ImportJob`, `ImportFichier`, `ImportErreur`, l'enum
`entity/StatutImport` (`estActif()`), et `repository/ImportJobRepository`, `ImportFichierRepository`,
`ImportErreurRepository` (Spring Data, sans méthode propre à ce stade).

**`service/TableImport`** (enum, le mapping) : pour chaque table, son nom en base, son ordre
(`getOrdre()`, 1 à 11), ses colonnes attendues, l'id obligatoire ou facultatif, le caractère
référentiel, et ses références (`Reference(colonne, table parente, obligatoire)`). Le responsable est
toujours facultatif, le parent et le rôle obligatoires.

| Ordre | Table | Colonnes | Références | Id |
|---|---|---|---|---|
| 1 | role (référentiel) | id, nom, niveau, description | — | obligatoire |
| 2 | type_ressource (référentiel) | id, nom | — | obligatoire |
| 3 | clerge | id, nom, prenom, date_naissance, hierarchie, telephone, email, role_id | role | obligatoire |
| 4 | diocese | id, nom, carte_qgis, presentation, coordonnees, responsable_id | clerge | obligatoire |
| 5 | region | id, nom, carte_qgis, diocese_id, responsable_id | diocese, clerge | obligatoire |
| 6 | district | id, nom, carte_qgis, region_id, responsable_id | region, clerge | obligatoire |
| 7 | paroisse | id, nom, carte_qgis, district_id, responsable_id | district, clerge | obligatoire |
| 8 | eglise | id, nom, adresse, localisation, historique, paroisse_id, responsable_id, lien_facebook | paroisse, clerge | obligatoire |
| 9 | ressource | id, nom, adresse, localisation, type_id, eglise_id, responsable_id | type_ressource, eglise, clerge | facultatif |
| 10 | horaire_culte | id, jour, libelle, debut, fin, eglise_id | eglise | facultatif |
| 11 | photo | id, url, description, date_ajout, type_entite, entite_id | eglise, ressource ou clerge selon `type_entite` (contrôlé par le traitement des photos) | facultatif |

- `detecter(enTete)` : la table dont l'ensemble des colonnes est exactement celui de l'en-tête, dans
  un ordre libre.
- `plusProche(enTete)` : la table qui partage le plus de colonnes avec l'en-tête, pour le message
  d'erreur.

**`service/LecteurCsv.lireLot(fichiers, erreurs)`** : lit des `FichierSource(nom, contenu)` (octets
copiés en mémoire) et renvoie un `FichierLu(nom, table, lignes, valide)` par fichier, trié dans
l'ordre de traitement (fichiers sans table à la fin). L'en-tête est normalisé (espaces retirés,
minuscules). Une erreur de fichier est consignée dans le collecteur et rend le fichier non valide,
sans bloquer les autres :

- extension autre que `.csv` ;
- fichier vide ;
- plus de 1 Mo ;
- encodage autre qu'UTF-8 strict (BOM accepté) ;
- guillemets non fermés ;
- en-tête absent, avec une colonne répétée, ou non reconnu (le message indique la table la plus
  proche, les colonnes manquantes et les colonnes inconnues) ;
- plus de 10 000 lignes ;
- table déjà fournie par un autre fichier : l'erreur porte sur le second fichier.

L'ancienne méthode `lire(MultipartFile, colonnes)` de l'import du clergé est conservée sans
changement.

**`service/CollecteurErreursImport`** : regroupe les erreurs identiques (fichier, colonne, description)
et range les lignes concernées en plages.

- `ajouter(fichier, table, colonne, description, ligne)` et `ajouterErreurFichier(fichier, table,
  description)` alimentent le collecteur.
- `fusionner(autre)` réunit les collecteurs de fichiers contrôlés en parallèle.
- `versEntites(job)` produit les lignes de `import_erreur`, sans plafond.
- `versDTO()` (plafond de 100 groupes) reste utilisé par l'import du clergé.
- `getTotal()` compte une erreur par ligne et par règle, et une par erreur de fichier.

**`service/ValeursImport`** (statique) : normalisation et analyse communes à toutes les tables. Une
méthode `lire…` renvoie `null` si le format est invalide.

- `normaliserTexte` (vide → `null`), `cleComparaison` (sans accents, minuscules) ;
- `normaliserTelephone` (`+261 3X XX XXX XX`), `chiffresTelephone` ;
- `lireEntier`, `lireDate` (`FORMAT_DATE_FR` jj/mm/aaaa, `FORMAT_DATE_ISO` aaaa-mm-jj), `lireHeure`
  (`HH:mm[:ss]`) ;
- `lireEmail` (en minuscules), `estUrlHttp`.

`ClergeImportService` délègue sa normalisation à cette classe.

**Contrôle et résolution (phase 3)** :

- **`service/ImportExecuteur.controler(fichiers)`** (`@Transactional(readOnly = true)`) : lecture du lot,
  phase « valeurs » de chaque fichier lisible, puis phase « références » table par table, dans l'ordre.
  Il renvoie un `ResultatControle(fichiers, lignes par table, erreurs)` ; `lignesLues()` additionne les
  lignes des fichiers lisibles. Il exige un traitement par table, et un seul.
- **`service/ImportTableHandler<E>`** (abstraite), une sous-classe `@Service` par table :
  - `valider(fichier, erreurs)` contrôle le nombre de champs, l'id (entier strictement positif,
    obligatoire selon la table, unique dans le fichier) et le format des références, puis construit
    l'entité avec `construire` ;
  - `resoudre(lignes, contexte, erreurs)` résout les références, appelle `apresResolution`, rapproche
    les référentiels de la base (`existantAReutiliser`) et signale les doublons de clé métier
    (`cles`, `clesEnBase`) dans le fichier, puis parmi les lignes actives en base (sauf pour les
    référentiels).
- **`service/NomParParentImportHandler<E>`** : clé métier (nom, parent) pour diocèse (nom seul), région,
  district, paroisse, église et ressource.
- **`service/ControleLigne`** : lecture contrôlée d'une colonne. Méthodes : `texte` (longueur),
  `entierPositif`, `entier` (minimum), `datePassee`, `heure`, `telephone`, `email`, `url`, `parmi` (liste
  fermée, forme canonique), `point` et `polygone` (WKT). Chacune renvoie `null` et consigne l'erreur.
- **`service/LigneValidee<E>`** : une ligne contrôlée, avec son fichier, son numéro, son id de fichier,
  l'entité à créer, ses références brutes, ses cibles résolues, un indicateur d'erreur, et l'id en base
  réutilisé (référentiels).
  - Une cible (`Cible`) est soit une ligne du lot, soit une ligne en base (`idBase`), soit
    non vérifiable.
  - `cle()` renvoie `L<id fichier>` ou `B<id base>`, qui sert à comparer les doublons sous un même
    parent.
- **`service/ContexteImport`** : tables lisibles et illisibles du lot, lignes indexées par id de
  fichier, résolution des références. Les id actifs en base sont lus une fois par table, par
  **`repository/ReferencesImportRepository.idsActifs(table)`** (SQL natif, liste blanche indexée par
  `TableImport`, filtre `etat = 1` sur les tables à suppression logique).

**Écriture (phase 4)** :

- **`ImportExecuteur.importer(fichiers, simulation)`** : lecture et valeurs hors transaction, puis une
  seule transaction (`TransactionTemplate`). Elle prend le verrou `VerrouImportRepository.CLE_IMPORT_DONNEES`,
  résout les références et les doublons, et, s'il n'y a aucune erreur, écrit les tables dans l'ordre
  puis fait un `flush`. Elle renvoie un `ResultatImport(controle, ecrit, lignesCreees par table)` ;
  `totalLignesCreees()` en fait la somme.
  - En simulation, l'import fait les mêmes contrôles dans une transaction en lecture seule
    (`controler`) et n'écrit rien.
  - Une exception pendant l'écriture annule tout.
- **`ImportTableHandler.ecrire(lignes, liaison)`** : pour chaque ligne qui ne réutilise pas une ligne en
  base, `lier` pose les relations, puis l'entité est enregistrée (`persist`, id `IDENTITY` attribué
  tout de suite). Elle renvoie le nombre de lignes créées.
- **`service/LiaisonImport`** :
  - `entite(ligne, colonne, type)` renvoie le parent : l'entité du lot déjà enregistrée, ou une
    référence JPA (`getReference`) pour une ligne en base ;
  - `id(ligne, colonne)` renvoie l'id en base de la ligne visée (`entite_id` des photos) ;
  - une cible non vérifiable lève une `IllegalStateException`, ce qui n'arrive pas pour un lot sans
    erreur.

**Règles par table** (en plus de l'id et des références) :

| Table | Colonnes contrôlées | Clé de doublon |
|---|---|---|
| role | nom obligatoire (100), niveau obligatoire (entier `>= 1`), description | niveau ; nom. Même niveau et même nom en base : réutilisé. Même niveau et autre nom, ou même nom et autre niveau : erreur |
| type_ressource | nom obligatoire (100) | nom. Même nom en base : réutilisé |
| clerge | nom obligatoire (100), prenom (100), date_naissance jj/mm/aaaa et pas dans le futur, hierarchie obligatoire et égale au nom du rôle visé (enregistrée sous ce nom), telephone (mobile malgache, `+261 3X XX XXX XX`), email (150, minuscules) | (nom, prénom), téléphone ou e-mail |
| diocese | nom obligatoire (150), carte_qgis (POLYGON WKT), presentation, coordonnees (100) | nom |
| region, district, paroisse | nom obligatoire (150), carte_qgis (POLYGON WKT) | (nom, parent) |
| eglise | nom obligatoire (150), adresse (255), localisation (POINT WKT), historique, lien_facebook (http(s), 255) | (nom, paroisse) |
| ressource | nom obligatoire (150), adresse (255), localisation (POINT WKT) | (nom, église) |
| horaire_culte | jour obligatoire (Lundi à Dimanche, forme canonique), libelle (150), debut obligatoire, fin facultative et après debut (HH:mm ou HH:mm:ss) | (église, jour, début) |
| photo | url obligatoire (http(s), 255), description (255), date_ajout aaaa-mm-jj et pas dans le futur (date du jour si vide), type_entite obligatoire (eglise, ressource ou clerge), entite_id obligatoire, résolu dans la table de type_entite | (type, entité, url) |

**Géométries** : les valeurs WKT des fichiers (`carte_qgis`, `localisation`) sont lues par
`GeometrieMapper.depuisWkt` et `pointDepuisWkt` ([module-geographie.md](module-geographie.md)).

## Décisions techniques et raisons

- **Table détectée par l'en-tête, pas par le nom du fichier** : les noms (« ACA data v1 - diocèse.csv »)
  sont libres et accentués, alors que les 11 ensembles de colonnes sont tous distincts.
- **Ordre fixe, déduit des clés étrangères** : une table n'est traitée qu'après les tables qu'elle
  référence. Un test le vérifie pour chaque référence.
- **Identifiants remappés** (choix du 2026-12-15) : l'`id` d'un fichier ne sert qu'à relier les
  fichiers d'un même import ; la base génère les siens. Une référence vise une ligne du lot si le
  fichier de la table parente est envoyé, sinon une ligne active déjà en base.
- **Id facultatif pour les tables feuilles** (ressource, horaire_culte, photo), obligatoire et unique
  ailleurs ; un id en double est une erreur.
- **Référentiels réutilisés** : une ligne de `role` (clé `niveau`) ou de `type_ressource` (clé `nom`
  normalisé) déjà en base n'est pas recréée. Sans cela, `role.csv` échouerait toujours contre les rôles
  de `400-data.sql`.
- **Données en insertion seule** : un doublon de clé métier, dans le fichier ou en base, est une
  erreur, jamais une mise à jour. C'est ce qui protège d'un réimport.
- **Erreur de fichier non bloquante** : tous les fichiers sont contrôlés, pour que le rapport soit
  complet dès le premier envoi.
- **Erreurs identiques sur une seule ligne**, et jamais la valeur fautive (données personnelles) : le
  rapport reste court, et l'unicité est garantie par la base.
- **Un seul import actif, garanti par la base** (`uk_import_job_actif`) plutôt que par un simple
  contrôle applicatif.
- **Tables techniques dans `003-technique.sql`**, séparées des tables métier de `002-table.sql`
  (choix de l'utilisateur).
- **Résolution « lot, sinon base »** : une référence vise le fichier de sa table s'il est dans le lot,
  même si la ligne existe aussi en base. On peut ainsi importer une table seule contre des données déjà
  en place, sans ambiguïté sur le sens d'un id.
- **Référence vers un fichier illisible non vérifiée** : l'import échoue déjà sur ce fichier, et des
  centaines d'erreurs « introuvable » masqueraient la vraie cause.
- **Doublon contre la base seulement si le parent est en base** : une clé « sous un parent du lot »
  (`L…`) ne peut pas exister en base. Le réimport reste bloqué : en remontant la chaîne, le premier parent est
  une table sans parent (diocèse) ou un parent en base, tous deux comparés à la base (vérifié par
  `ImportEcriturePostgisIntegrationTest`).
- **`debut` obligatoire et `fin` facultative pour un horaire**, alors que la base accepte les deux
  vides : un horaire sans début n'a pas de sens. **Nom de rôle unique dans le fichier**, en plus du
  niveau.
- **Contrôle sans écriture d'abord** : toutes les erreurs de tous les fichiers sont connues avant toute
  écriture, ce qui rend le tout ou rien (phase 4) simple.
- **Verrou pris avant la résolution** (phase 4) plutôt qu'une seconde vérification des doublons après
  le contrôle : les doublons ne sont contrôlés qu'une fois, sous verrou, et aucun import concurrent ne
  peut écrire entre ce contrôle et l'écriture. Les valeurs, qui n'utilisent pas la base, sont
  contrôlées avant, sans verrou.
- **Clé de verrou commune** avec l'import du clergé seul (`CLE_IMPORT_DONNEES` = `CLE_IMPORT_CLERGE`,
  4001) : les deux écrivent dans `clerge` et sont ainsi sérialisés.
- **Statuts en français, alignés sur R-ASY-02** : `EN_ATTENTE` / `EN_COURS` / `REUSSI` / `ECHOUE`
  correspondent à `pending` / `running` / `succeeded` / `failed`.

## État actuel connu

- Phases 2 à 4 livrées le 2026-12-15 : tables, entités, mapping, lecture d'un lot, collecte des
  erreurs, contrôle complet (`ImportExecuteur.controler`) et écriture en tout ou rien
  (`ImportExecuteur.importer`). **Aucun endpoint** n'utilise encore l'import généralisé, et
  l'historique (`import_job`…) n'est pas encore alimenté.
- Écriture vérifiée sur base réelle : `ImportEcriturePostgisIntegrationTest` (4 tests) et
  `ImportEcritureAnnuleePostgisIntegrationTest` (1 test) ([tests.md](tests.md)).
- Couverture : `TableImportTest` (8 tests, dont les 11 en-têtes réels de `data/`), `LecteurCsvTest` (11),
  `CollecteurErreursImportTest` (6), `ValeursImportTest` (7), `GeometrieMapperTest` (WKT) et
  `ImportHistoriquePostgisIntegrationTest` (5, sur base réelle) ([tests.md](tests.md)).
- Couverture de la phase 3 : `ImportExecuteurTest` (13 tests, règles de chaque table),
  `ImportDonneesReellesTest` (fichiers de `data/`, ignoré sans ce dossier) et
  `ImportControlePostgisIntegrationTest` (3 tests, base réelle).
- **Fichiers de `data/`** (exclus du dépôt), contrôlés le 2026-12-15 : 439 lignes lues, **22 erreurs**
  regroupées en 8 lignes, donc rien ne serait écrit :
  - clerge : e-mail invalide (ligne 9), `role_id = 0` (lignes 24 et 70), téléphone invalide (ligne 72) ;
  - eglise : `paroisse_id` vide (ligne 222) ;
  - ressource : `eglise_id` vide (lignes 17, 27-31, 38), `type_id` vide (lignes 18, 27-29, 34-35, 38) ;
  - horaire_culte : id 1 en double (lignes 2-3) ;
  - photos : la ressource 1 est introuvable (ligne 4 ; les ressources du fichier n'ont pas d'id).

  Tout le reste est conforme. Les rôles Évêque … Diacre seraient rapprochés de la base, et
  « Responsable » (niveau 7) créé. Ces lignes sont à corriger à la source.

## Écarts connus avec le code / dette identifiée

- **Deux imports coexistent** jusqu'à la phase 5 : l'import du clergé (`ClergeImportService`,
  `POST /api/clerges/imports`) et le socle de l'import généralisé.
- `ImportErreurDTO` (import du clergé) nomme `regle` ce que `import_erreur` nomme `description`.
- Les tests se lancent dans le conteneur JDK 21, sur les sources envoyées par un flux `tar`
  ([tests.md](tests.md)) : le poste n'a pas de `javac` 21, et le montage Docker du disque externe est
  instable.
- Le clergé exige désormais un `id` (il relie les fichiers), alors que l'import du clergé seul
  l'ignore. Les deux règles coexistent jusqu'à la phase 5.

## Dernière mise à jour

2026-12-15 — Phase 4 : écriture en tout ou rien (`ImportExecuteur.importer`, `ImportTableHandler.ecrire` et `lier`, `LiaisonImport`), verrou avant la résolution, clé de verrou commune avec l'import du clergé.

2026-12-15 — Phase 3 : contrôle des valeurs et des références sans écriture (traitements par table, `ContexteImport`, `ImportExecuteur.controler`, `ReferencesImportRepository`) ; règles par table ; rapport sur les fichiers de `data/`.

2026-12-15 — Création du fichier : phase 2 de l'import généralisé (tables techniques, `TableImport`, `LecteurCsv.lireLot`, `CollecteurErreursImport` par fichier, `ValeursImport`).
