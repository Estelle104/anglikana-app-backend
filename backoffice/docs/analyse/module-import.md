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
| 3 | Contrôle des valeurs et des références, sans écriture | à faire |
| 4 | Écriture en tout ou rien | à faire |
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
référentiel, et ses références (`Reference(colonne, table parente)`).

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
- **Statuts en français, alignés sur R-ASY-02** : `EN_ATTENTE` / `EN_COURS` / `REUSSI` / `ECHOUE`
  correspondent à `pending` / `running` / `succeeded` / `failed`.

## État actuel connu

- Phase 2 livrée le 2026-12-15 : tables, entités, mapping, lecture d'un lot, collecte des erreurs.
  **Aucun endpoint** n'utilise encore l'import généralisé.
- Couverture : `TableImportTest` (8 tests, dont les 11 en-têtes réels de `data/`), `LecteurCsvTest` (11),
  `CollecteurErreursImportTest` (6), `ValeursImportTest` (7), `GeometrieMapperTest` (WKT) et
  `ImportHistoriquePostgisIntegrationTest` (5, sur base réelle) ([tests.md](tests.md)).
- Fichiers de `data/` (exclus du dépôt) : leurs en-têtes sont reconnus. Le contrôle des valeurs
  (phase 3) devra signaler au moins :
  - `role_id = 0` aux lignes 24 et 70 du clergé ;
  - une église sans `paroisse_id` ;
  - 7 ressources sans `type_id` ou sans `eglise_id` ;
  - l'id 1 en double dans les horaires ;
  - une photo qui vise une ressource sans id.

## Écarts connus avec le code / dette identifiée

- **Deux imports coexistent** jusqu'à la phase 5 : l'import du clergé (`ClergeImportService`,
  `POST /api/clerges/imports`) et le socle de l'import généralisé.
- `ImportErreurDTO` (import du clergé) nomme `regle` ce que `import_erreur` nomme `description`.
- Les tests se lancent dans le conteneur JDK 21 sur une copie des sources ([tests.md](tests.md)) : le
  poste n'a pas de `javac` 21, et le montage Docker du disque externe est instable.

## Dernière mise à jour

2026-12-15 — Création du fichier : phase 2 de l'import généralisé (tables techniques, `TableImport`, `LecteurCsv.lireLot`, `CollecteurErreursImport` par fichier, `ValeursImport`).
