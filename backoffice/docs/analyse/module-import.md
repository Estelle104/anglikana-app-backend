# Import généralisé des données

## Vue d'ensemble

L'import généralisé (sprint 4) charge en une seule fois les données de toute l'application à partir de
fichiers CSV : un fichier par table, de `role` à `photo`. Il remplace l'import du clergé seul
(`POST /api/clerges/imports`), retiré à la phase 5.

Ce fichier couvre le **traitement** d'un lot de fichiers : mapping, lecture, contrôle, règles par
table, écriture. L'**exécution** (endpoint unique `POST /api/imports`, job asynchrone, historique,
consultation) relève de [module-import-jobs.md](module-import-jobs.md).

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
| 5 | Job asynchrone, endpoint unique, retrait de l'import du clergé ([module-import-jobs.md](module-import-jobs.md)) | livrée le 2026-12-15 |

## Structure / composants

**Tables techniques, entités et repositories de l'historique** : voir
[module-import-jobs.md](module-import-jobs.md).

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

**`service/CollecteurErreursImport`** : regroupe les erreurs identiques (fichier, colonne, description)
et range les lignes concernées en plages.

- `ajouter(fichier, table, colonne, description, ligne)` et `ajouterErreurFichier(fichier, table,
  description)` alimentent le collecteur.
- `fusionner(autre)` réunit les collecteurs de fichiers contrôlés en parallèle.
- `versEntites(job)` produit les lignes de `import_erreur`, sans plafond.
- `getTotal()` compte une erreur par ligne et par règle, et une par erreur de fichier.

**`service/ValeursImport`** (statique) : normalisation et analyse communes à toutes les tables. Une
méthode `lire…` renvoie `null` si le format est invalide.

- `normaliserTexte` (vide → `null`), `cleComparaison` (sans accents, minuscules) ;
- `normaliserTelephone` (`+261 3X XX XXX XX`), `chiffresTelephone` ;
- `lireEntier`, `lireDate` (`FORMAT_DATE_FR` jj/mm/aaaa, `FORMAT_DATE_ISO` aaaa-mm-jj), `lireHeure`
  (`HH:mm[:ss]`) ;
- `lireEmail` (en minuscules), `estUrlHttp`.

**Contrôle et résolution (phase 3)** :

- **`service/ImportExecuteur.controler(fichiers)`** (transaction en lecture seule) : lecture du lot,
  phase « valeurs » des fichiers lisibles **en parallèle** (une tâche du pool `importExecutor` par
  fichier, chacune avec son collecteur d'erreurs, réunis ensuite par `fusionner`), puis phase
  « références » table par table, dans l'ordre.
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
| ressource | nom obligatoire (150), adresse (255), localisation (POINT WKT) ; `type_id` et `eglise_id` facultatifs (V6) | (nom, église) ; sans église, parent « aucun » : deux ressources de même nom sans église sont des doublons |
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
- **Erreurs identiques sur une seule ligne**, un seul import actif, tables techniques dans
  `003-technique.sql` : voir [module-import-jobs.md](module-import-jobs.md).
- **Résolution « lot, sinon base »** : une référence vise le fichier de sa table s'il est dans le lot,
  même si la ligne existe aussi en base. On peut ainsi importer une table seule contre des données déjà
  en place, sans ambiguïté sur le sens d'un id.
- **Référence vers un fichier illisible non vérifiée** : l'import échoue déjà sur ce fichier, et des
  centaines d'erreurs « introuvable » masqueraient la vraie cause.
- **Parent facultatif vide = parent « aucun »** (`NomParParentImportHandler.SANS_PARENT`) : deux
  ressources de même nom sans église sont des doublons, entre elles comme avec la base. Un parent
  obligatoire vide reste une erreur de valeur, sans clé de doublon.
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
- **Clé de verrou unique** `CLE_IMPORT_DONNEES` (4001), depuis le retrait de l'import du clergé seul
  (phase 5) qui la partageait.

## État actuel connu

- Les 5 phases sont livrées le 2026-12-15. Le traitement est appelé par le job de
  `POST /api/imports` ([module-import-jobs.md](module-import-jobs.md)), vérifié de bout en bout sur les
  fichiers de `data/`.
- Écriture vérifiée sur base réelle : `ImportEcriturePostgisIntegrationTest` (4 tests) et
  `ImportEcritureAnnuleePostgisIntegrationTest` (1 test) ([tests.md](tests.md)).
- Couverture : `TableImportTest` (8 tests, dont les 11 en-têtes réels de `data/`), `LecteurCsvTest` (11),
  `CollecteurErreursImportTest` (5), `ValeursImportTest` (7) et `GeometrieMapperTest` (WKT)
  ([tests.md](tests.md)).
- Couverture de la phase 3 : `ImportExecuteurTest` (13 tests, règles de chaque table),
  `ImportDonneesReellesTest` (fichiers de `data/`, ignoré sans ce dossier) et
  `ImportControlePostgisIntegrationTest` (3 tests, base réelle).
- **Fichiers de `data/`** (exclus du dépôt) :
  - le premier contrôle (2026-12-15) relevait 22 erreurs ;
  - l'utilisateur les a corrigées à la source, et a retiré ses colonnes de repère ;
  - `ressource.csv` est numéroté de 1 à 38 ;
  - les 7 ressources sans église et les 7 sans type sont acceptées depuis V6.

  Import de bout en bout le 2026-12-15, sur une base neuve :
  - simulation `REUSSI`, 439 lignes lues, **0 erreur** ;
  - import réel `REUSSI`, 438 lignes créées (l'Évêque, déjà en base, est réutilisé) ;
  - réimport refusé (doublons) ;
  - la photo de ressource vise la ressource 1 du fichier.

## Écarts connus avec le code / dette identifiée

- Les tests se lancent dans le conteneur JDK 21, sur les sources envoyées par un flux `tar`
  ([tests.md](tests.md)) : le poste n'a pas de `javac` 21, et le montage Docker du disque externe est
  instable.

## Dernière mise à jour

2026-12-15 — Ressource : `type_id` et `eglise_id` facultatifs (V6), clé (nom, église) avec parent « aucun » ; fichiers de `data/` corrigés : import sans erreur.

2026-12-15 — Phase 5 : contrôle des valeurs en parallèle ; import du clergé seul retiré ; tables techniques, historique et décisions associées déplacés dans [module-import-jobs.md](module-import-jobs.md) (découpage du fichier, qui dépassait 300 lignes).

2026-12-15 — Phase 4 : écriture en tout ou rien (`ImportExecuteur.importer`, `ImportTableHandler.ecrire` et `lier`, `LiaisonImport`), verrou avant la résolution, clé de verrou commune avec l'import du clergé.

2026-12-15 — Phase 3 : contrôle des valeurs et des références sans écriture (traitements par table, `ContexteImport`, `ImportExecuteur.controler`, `ReferencesImportRepository`) ; règles par table ; rapport sur les fichiers de `data/`.

2026-12-15 — Création du fichier : phase 2 de l'import généralisé (tables techniques, `TableImport`, `LecteurCsv.lireLot`, `CollecteurErreursImport` par fichier, `ValeursImport`).
