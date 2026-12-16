# CHANGELOG — backoffice/docs/analyse

> Ajout en fin de fichier uniquement : une nouvelle entrée par changement, jamais de réécriture.

## 2026-11-20 — Création des conventions de code
Fichier créé : `conventions-code.md`. Relevé du style de code observé dans `backoffice/src`,
`database/` et `backoffice/migrations/`, avec la liste des incohérences (§15).

## 2026-11-20 — Mise en place du système documentaire
Structure inspirée de `note_backoffice/docs/analyse` (projet note_all) : un INDEX lu en premier, des
fichiers de détail par domaine au plan commun à 6 sections, et ce CHANGELOG.

Fichiers créés : `INDEX.md`, `CHANGELOG.md`, `generalite.md`, `structure-backoffice.md`,
`securite-authentification.md`, `module-hierarchie.md`, `module-clerge.md`, `module-ressource.md`,
`module-geographie.md`, `module-tableau-bord.md`, `entites-sans-api.md`, `tests.md`.

Fichiers existants conservés tels quels comme fichiers de référence (hors plan commun) :
`stack-technique.md`, `conventions-code.md`.

Raison : rendre la documentation adressable par domaine, pour lire et mettre à jour uniquement ce
qui concerne la tâche. Le protocole est défini dans `CLAUDE.md` §2.

## 2026-11-20 — Renvoi vers l'INDEX dans les fichiers de référence
Fichiers impactés : `stack-technique.md`, `conventions-code.md`. Ajout d'une ligne « Voir aussi :
INDEX.md » dans l'en-tête de chacun, pour les relier au système documentaire. Contenu inchangé par
ailleurs.

## 2026-11-20 — Swagger / OpenAPI (springdoc 3.1.1)
Fichiers impactés : `generalite.md`, `stack-technique.md`, `securite-authentification.md`,
`structure-backoffice.md`, `module-geographie.md`, `conventions-code.md`. Changements :
- ajout de la dépendance springdoc et de `config/OpenApiConfig` (schéma `bearerAuth`) ;
- accès public à `/swagger-ui/**`, `/swagger-ui.html` et `/v3/api-docs/**` ;
- annotation des 56 endpoints, et convention d'annotation des contrôleurs.

Corrections de la documentation existante :
- `/api/test/protected` répond `403` sans jeton (il n'est pas public en pratique) ;
- une exception non traitée sur une requête anonyme sort en `403` ;
- `EgliseController` déclare sa propre constante `SRID_GPS`.

## 2026-11-20 — Convention Swagger rendue obligatoire
Fichier impacté : `conventions-code.md` (§7, sous-section « Documentation Swagger »). Ajout d'un renvoi
vers `CLAUDE.md` §3.1 (version 1.1), qui impose désormais de documenter dans Swagger tout endpoint
créé ou modifié, dans la même tâche.

## 2026-11-20 — Sprint 3 : RBAC par niveau et périmètre, suppression logique
Fichiers impactés : `securite-authentification.md`, `module-hierarchie.md`, `module-clerge.md`,
`module-ressource.md`, `module-geographie.md`, `module-tableau-bord.md`, `entites-sans-api.md`,
`generalite.md`, `structure-backoffice.md`, `tests.md`, `conventions-code.md`. Changements :
- fin du rôle ADMIN : rôles Katekista (1) … Évêque (5) portés par `role.niveau` ; périmètre déduit de
  `responsable_id` (entité et descendance) ;
- annotations `@LevelRequired`, `@NeedAuthorisation`, `@CascadeAuthorised` (package `security/`),
  `config/MethodSecurityConfig`, `PerimetreRepository`, route `GET /api/moi` (57 endpoints) ;
- `/api/auth/register`, CRUD du clergé, création de diocèse et import QGIS réservés au niveau 5 ;
  tableau de bord réservé au périmètre du responsable ;
- suppression logique (`etat` = 1 / -1) sur la hiérarchie, les ressources et le clergé ; refus `409`
  tant qu'une fille directe est active, ou qu'un clergé est responsable actif ;
- migration `V3__sprint3_rbac.sql` et son rollback ; scripts `database/` mis à jour ;
- nouvelles suites de tests (104 tests).

Écarts retirés parce que le code les corrige : `/register` public, rôle mis en majuscules avec ses
accents, suppression en cascade sans confirmation, suppression d'un clergé référencé ⇒ 500. Écarts
reformulés : parent absent ou inconnu (hiérarchie, ressource). Écarts ajoutés : rollback V3
approximatif, niveau du rôle indépendant des responsabilités, transmission des droits par
`responsableId`, aucune restauration d'une ligne supprimée.

## 2026-11-20 — Sprint 3 : référence technique et INDEX
Fichiers impactés : `stack-technique.md` (§4 Sécurité : règles d'URL, RBAC par annotations, règle
« protéger toute nouvelle route d'écriture ») et `INDEX.md` (périmètre de code de
`securite-authentification.md` : `security/**`, `config/MethodSecurityConfig`,
`controller/MoiController`, `repository/PerimetreRepository`, `dto/ProfilDTO`).

## 2026-11-22 — `/register` public, endpoint temporaire de hachage, comptes de test
Fichiers impactés : `securite-authentification.md`, `stack-technique.md`, `generalite.md`,
`module-ressource.md`, `structure-backoffice.md`, `tests.md`. Changements :
- `POST /api/auth/register` redevient public (`@LevelRequired(5)` retiré, `permitAll`) ;
- endpoint temporaire `POST /api/outils/hash` (`OutilController`), public, à supprimer ;
- `400-data.sql` : Archidiacre (clergé 6, région 1), Presbytère (clergé 7, paroisse 1), clergé 8 sans
  responsabilité, 2 types de ressource, 1 ressource, 7 comptes de test couvrant les 5 niveaux ;
- 107 tests.

Écarts ajoutés : `/register` public, `register` en 500 sans `clergeId` ou pour un clergé déjà doté
d'un compte, endpoint temporaire public, comptes au mot de passe connu sur toute base neuve. Écarts
reformulés : types de ressource (`module-ressource.md`), données vides de `400-data.sql`
(`generalite.md`). La procédure « premier compte en SQL » est remplacée par les comptes de test.

## 2026-11-22 — Suppression de l'endpoint temporaire de hachage
Fichiers impactés : `securite-authentification.md`, `stack-technique.md`, `structure-backoffice.md`,
`tests.md`. L'endpoint `POST /api/outils/hash` (`OutilController`), sa règle `permitAll` et son test
sont supprimés après validation des comptes de test : 13 contrôleurs, 104 tests. L'écart « endpoint
temporaire public » est retiré ; les comptes de test de `400-data.sql` restent.

## 2026-12-09 — Réorganisation des dossiers de documentation
Fichiers impactés : tous les fichiers de `hdoc/app/` et `hdoc/source/` (déplacés, contenu inchangé),
`INDEX.md`, `generalite.md`, `conventions-code.md`, `stack-technique.md`, `CHANGELOG.md` (renvois).
Rangement aligné sur note_all : `hdoc/app/` → `backoffice/docs/analyse/` ;
`hdoc/app/regle-rest/` → `backoffice/docs/regle-rest/`, au même niveau qu'`analyse/` ;
`hdoc/source/` → `roadmap/` à la racine. Le référentiel REST est ajouté aux fichiers de référence
de l'INDEX. `CLAUDE.md` et le commentaire de `docker-compose.yml` pointent vers les nouveaux
chemins. Les entrées précédentes de ce journal gardent les anciens chemins `hdoc/`.

## 2026-12-15 — Rôles alignés sur le fichier d'import du clergé
Fichiers impactés : `generalite.md`, `entites-sans-api.md`, `securite-authentification.md`.
La table `role` suit la numérotation du fichier d'import du clergé : Évêque 1 (niveau 5), Archidiacre 2
(4), Doyen 3 (3), Presbytère 4 (2), Katekista 5 (1), Diacre 6 (0, aucun droit d'administration).
`002-table.sql` (`ck_role_niveau` de 0 à 5), `400-data.sql` (rôles et `role_id` du jeu de test, niveaux
inchangés) et nouvelle migration `V4__sprint4_roles.sql` avec son rollback, testés sur une base neuve
et sur une base à l'ancien schéma. Écart précisé : l'inscription publique, maintenue, donne accès aux
niveaux importés.

## 2026-12-15 — Import généralisé, phase 1 : inversion des niveaux
Fichiers impactés : `securite-authentification.md`, `generalite.md`, `tests.md`.

Échelle des niveaux inversée par la migration V5 : 1 = Évêque (administrateur) … 5 = Katekista,
6 = Diacre ; plus le niveau est grand, plus l'accès est restreint (`niveau >= 1`, sans borne haute).
`@LevelRequired(n)` accorde l'accès si `niveau <= n` ; les opérations d'administration passent de
`@LevelRequired(5)` à `@LevelRequired(1)`. `LevelRequired.TOUT_COMPTE` pour `/api/moi` ; un compte sans
rôle n'a aucun autre accès et reçoit `niveau = null` dans les réponses. `002-table.sql` et
`400-data.sql` alignés ; tests convertis (145 tests).

## 2026-12-15 — Import généralisé, phase 2 : historique, lecture et mapping
Fichiers impactés : `module-import.md` (créé), `INDEX.md`, `generalite.md`, `module-geographie.md`,
`structure-backoffice.md`, `tests.md`.

Nouveau fichier de détail `module-import.md` pour l'import généralisé : tables techniques de
`003-technique.sql` (`import_job`, `import_fichier`, `import_erreur`, un seul import actif, une ligne par
erreur identique), mapping `TableImport` (table détectée par l'en-tête, ordre de traitement de `role` à
`photo`), `LecteurCsv.lireLot` (erreurs de fichier non bloquantes, table en double),
`CollecteurErreursImport` par fichier, `ValeursImport`, et lecture WKT de `GeometrieMapper`. INDEX : ligne
et règle de frontière de l'import. 185 tests.

## 2026-12-15 — Import généralisé, phase 3 : contrôle des valeurs et des références
Fichiers impactés : `module-import.md`, `INDEX.md`, `module-clerge.md`, `structure-backoffice.md`,
`tests.md`.

Contrôle complet d'un lot sans écriture : traitement par table (`ImportTableHandler`,
`NomParParentImportHandler`, 11 traitements), `ControleLigne`, `LigneValidee`, `ContexteImport`
(résolution « lot, sinon base », référence vers un fichier illisible non vérifiée),
`ReferencesImportRepository`, `ImportExecuteur.controler`. Règles par table, réutilisation des rôles et
des types de ressource, doublons dans le fichier et en base. Rapport sur les fichiers de `data/`
(22 erreurs). `module-clerge.md` renvoie vers `module-import.md` pour l'import par fichier. 202 tests.

## 2026-12-15 — Import généralisé, phase 4 : écriture en tout ou rien
Fichiers impactés : `module-import.md`, `structure-backoffice.md`, `tests.md`.

Écriture d'un lot sans erreur dans une seule transaction (`ImportExecuteur.importer`) : verrou
`CLE_IMPORT_DONNEES` (commun avec l'import du clergé) pris avant la résolution et les doublons, puis
écriture des tables dans l'ordre (`ImportTableHandler.ecrire` et `lier`, `LiaisonImport`), annulation
complète sur exception, simulation en lecture seule. Le réimport d'un lot reste bloqué par les
doublons de ses tables de tête. 207 tests.

## 2026-12-15 — Import généralisé, phase 5 : endpoint unique, jobs et historique
Fichiers impactés : `module-import-jobs.md` (créé), `module-import.md`, `INDEX.md`,
`securite-authentification.md`, `module-clerge.md`, `entites-sans-api.md`, `structure-backoffice.md`,
`generalite.md`, `conventions-code.md`, `tests.md`.

Endpoint unique `POST /api/imports` (`202` + `Location`), job asynchrone sur le pool `importExecutor`
(contrôle des valeurs en parallèle), historique (`import_job`, `import_fichier`, `import_erreur`) et
consultation paginée (`GET /api/imports`, `/{id}` avec `Retry-After`, `/{id}/erreurs`), reprise des
imports interrompus au démarrage. Import du clergé seul retiré (`POST /api/clerges/imports`).
`module-import.md` dépassant 300 lignes est découpé : le traitement y reste, l'exécution passe dans le
nouveau `module-import-jobs.md` (ligne et règle de frontière dans l'INDEX). Conventions : collections
paginées (`PageDTO`), journalisation d'un échec d'import. Document temporaire
`backoffice/docs/audit-import-csv.md` supprimé (décision D11, sur validation). 186 tests.

## 2026-12-15 — Découpage de conventions-code.md
Fichiers impactés : `conventions-controleurs.md` (créé), `conventions-code.md`, `INDEX.md` ; hors du
dossier : `CLAUDE.md`.

`conventions-code.md` dépassait 300 lignes : son §7 (routes, squelette CRUD, sécurité, documentation
Swagger) passe dans le nouveau fichier de référence `conventions-controleurs.md`, sur choix de
l'utilisateur. Le §7 d'origine ne garde qu'un renvoi, pour conserver la numérotation. Au passage, les
formules « niveau 5 (Évêque) » et `@LevelRequired(5)`, restées de l'échelle d'avant la V5, deviennent
« niveau 1 » et `@LevelRequired(1)` ; ajout de `TOUT_COMPTE` et des en-têtes Swagger (`@Header`).
`CLAUDE.md` (version 1.3) : exemple « Réservé au niveau 1 (Évêque) », renvoi Swagger vers
`conventions-controleurs.md` §4, liste des fichiers de référence.

## 2026-12-15 — Accès décrits avec l'échelle inversée (complément de la phase 1)
Fichiers impactés : `module-clerge.md`, `module-hierarchie.md`, `module-tableau-bord.md`,
`module-geographie.md`, `entites-sans-api.md`.

Ces fichiers décrivaient encore les accès avec l'échelle d'avant la V5 (« niveau 5 » pour l'Évêque) :
CRUD du clergé, création d'un diocèse, aperçu du tableau de bord et import des limites passent au
niveau 1 (`@LevelRequired(1)`) ; description des rôles de `400-data.sql` (id = niveau, Évêque 1 …
Diacre 6). Oubli de la phase 1, signalé et corrigé sur validation.

## 2026-12-15 — Ressource sans église ni type (V6) et import de data/ sans erreur
Fichiers impactés : `module-ressource.md`, `module-import.md`, `generalite.md`,
`securite-authentification.md`, `tests.md`.

Migration V6 : `ressource.eglise_id` et `ressource.type_id` deviennent facultatifs (« pour l'instant ») ;
import et liste des ressources d'une église adaptés ; limites de l'API REST pour une ressource sans
église consignées dans les écarts. Fichiers de `data/` corrigés par l'utilisateur, colonnes de repère
retirées, `ressource.csv` numéroté : simulation et import réel sans erreur (438 lignes créées).
Écart constaté : `400-data.sql` entièrement commenté, donc aucune donnée ni aucun compte sur une base
neuve ; premier compte de niveau 1 à prévoir. Tests rendus indépendants du jeu de démonstration ;
188 tests.

## 2026-12-16 — Docker : scripts SQL et sources copiés dans les images
Fichiers impactés : `generalite.md`, `stack-technique.md`.

Docker Desktop ne partage pas le disque externe du projet : les montages `./database` et
`./backoffice:/app` arrivaient vides (backend sans `pom.xml`, base sans table). Nouveau
`database/Dockerfile` (PostGIS + `database/*.sql`) ; le backend utilise les sources de son image ;
seul `~/.m2` reste monté. Plus de rechargement à chaud : `docker compose up -d --build` après une
modification, et `down -v` avant pour un script SQL. Vérifié par `down -v` puis `up --build` (19 tables)
et un import de `data/` sans erreur (438 lignes créées).

## 2026-12-16 — Sauvegarde de la base Docker (dataExport/)
Fichiers impactés : `generalite.md`.

Première sauvegarde complète de la base Docker (`dataExport/anglican_db_mg_backup_2026-12-16_0017.sql`,
schéma et données, après l'import de `data/`), vérifiée par restauration. Commandes de création et de
restauration documentées (`--clean --if-exists` à cause des schémas `tiger` et `topology` de l'image
PostGIS, `psql` récent pour `\restrict`). Contenu sensible signalé : `dataExport/` n'est pas exclu
par `.gitignore`.

## 2026-12-16 — dataExport/data.sql (données en INSERT seuls)
Fichiers impactés : `generalite.md`.

Nouveau fichier `dataExport/data.sql`, tiré de la sauvegarde sans en changer les données : 14 instructions
`INSERT INTO … VALUES` (une par table, 465 lignes de valeurs), sans la colonne `id`. Il se charge dans une
base qui a déjà le schéma, aux tables vides et aux séquences neuves, ce qui redonne les mêmes `id` et
recale les séquences (vérifié). Les risques en dehors de ce cas sont documentés : clés étrangères
décalées, `photo.entite_id` faux sans erreur.
