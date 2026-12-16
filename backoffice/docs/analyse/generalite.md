# Généralités du projet `anglikana-app-backend`

## Vue d'ensemble

Backend du **back-office** de l'application A.C.A (*Anglican Church Application*). L'application
recense les églises et infrastructures anglicanes de Madagascar. Le back-office est l'application web
de l'administrateur : il gère la hiérarchie ecclésiastique, le clergé, les ressources, les limites
géographiques QGIS et un tableau de bord. L'application mobile (hors ligne) et le frontend Angular sont
dans d'autres dépôts.

Contexte métier et planning : `roadmap/Cahier_des_charges_ACA.md` et `roadmap/ACA_Project.md`
(sprints 0 à 3 ; la branche courante est `features/sprint-3-RBAC`).

Versions, outils et commandes : [stack-technique.md](stack-technique.md), qui fait foi et n'est pas
dupliqué ici.

## Structure / composants

**Identité** (`backoffice/pom.xml`) :

| Propriété | Valeur |
|---|---|
| groupId / artifactId | `com.anglikana` / `backoffice` |
| Version | `0.0.1-SNAPSHOT` |
| Package racine | `com.anglikana.backoffice` (détail : [structure-backoffice.md](structure-backoffice.md)) |
| Point d'entrée | `BackofficeApplication.java` |
| Port | `8084` |

Les champs `name`, `description`, `url`, `licenses`, `developers` et `scm` du `pom.xml` sont vides
(valeurs par défaut de Spring Initializr).

**Domaine métier couvert** :

- Hiérarchie Diocèse → Région → District → Paroisse → Église ([module-hierarchie.md](module-hierarchie.md)) ;
- Clergé et ses responsabilités ([module-clerge.md](module-clerge.md)) ;
- Ressources (infrastructures rattachées à une église) et leurs types ([module-ressource.md](module-ressource.md)) ;
- Limites géographiques QGIS, recherche, églises d'une zone ([module-geographie.md](module-geographie.md)) ;
- Tableau de bord et statistiques ([module-tableau-bord.md](module-tableau-bord.md)) ;
- Authentification JWT et rôles ([securite-authentification.md](securite-authentification.md)) ;
- Tables prévues sans API : contributions, photos, horaires de culte ([entites-sans-api.md](entites-sans-api.md)).

**Configuration** (`backoffice/src/main/resources/application.properties`, fichier unique, sans profil) :

| Domaine | Propriété | Valeur / source |
|---|---|---|
| Serveur | `server.port` | `8084` |
| Datasource | `spring.datasource.url` | `jdbc:postgresql://localhost:5432/anglican_db_mg` (lancement hors Docker) |
| Datasource | `spring.datasource.username` / `password` | écrits en clair (voir « Écarts connus ») |
| JPA | `spring.jpa.hibernate.ddl-auto` | `update` |
| JWT | `jwt.secret` | clé HMAC base64, écrite en clair (voir « Écarts connus ») |
| JWT | `jwt.expiration` | `86400000` ms (24 h) |
| Envoi de fichiers | `spring.servlet.multipart.max-file-size` / `max-request-size` / `file-size-threshold` | `2MB` / `25MB` / `25MB` : au-delà, `413` ; fichiers gardés en mémoire, jamais écrits sur disque (import généralisé, [module-import-jobs.md](module-import-jobs.md)) |

En Docker, `SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME`, `SPRING_DATASOURCE_PASSWORD` et
`JWT_SECRET` (fournis par `docker-compose.yml` depuis `.env`) écrasent ces valeurs grâce au
*relaxed binding* de Spring Boot.

**Variables d'environnement** (`.env`, non versionné ; modèle `.env.example`) : `POSTGRES_DB`,
`POSTGRES_USER`, `POSTGRES_PASSWORD`, `JWT_SECRET` (clé base64 d'au moins 256 bits).

**Docker** (`docker-compose.yml`, `backoffice/Dockerfile`, `database/Dockerfile`) : deux conteneurs,
`eem-database` (PostGIS avec les scripts `database/*.sql` copiés dans l'image, port hôte 5434) et
`eem-backend` (`mvn spring-boot:run` sur les sources copiées dans l'image, sans montage du code ni
rechargement à chaud depuis le 2026-12-16). Après une modification du code : `docker compose up -d
--build`. Détail des
images, ports, volumes et commandes : [stack-technique.md §9](stack-technique.md).

**Sauvegardes de la base Docker** (`dataExport/`, à la racine) : fichiers `pg_dump` complets (schéma et
données, SQL en texte), nommés `<base>_backup_<date>_<heure>.sql`. Première sauvegarde le 2026-12-16,
juste après l'import des fichiers de `data/`.

- **Création** : `docker exec eem-database pg_dump -U <utilisateur> -d <base> --clean --if-exists
  --no-owner --no-privileges --encoding=UTF8 > dataExport/<fichier>.sql`. L'option `--clean
  --if-exists` est nécessaire, car l'image PostGIS crée déjà les schémas `tiger` et `topology` dans toute
  base neuve.
- **Restauration** (remplace tout le contenu de la base) : `docker exec -i eem-database psql -U
  <utilisateur> -d <base> < dataExport/<fichier>.sql`. Il faut un `psql` récent, comme celui du
  conteneur, à cause de l'instruction `\restrict` ajoutée par `pg_dump` 16.10 et suivants.
- **Vérifiée** le 2026-12-16 : restaurée dans une base PostGIS neuve et dans une base vide, avec les
  mêmes nombres de lignes par table.
- **`dataExport/data.sql`** (2026-12-16) : les données de cette sauvegarde, **seulement des `INSERT`**.
  Le fichier compte une instruction par table (`INSERT INTO public.<table> (<colonnes>) VALUES` suivi
  d'une ligne de valeurs par enregistrement), soit 14 tables non vides et 465 lignes, **sans la colonne
  `id`**. Les tables parentes viennent avant leurs enfants.
  - **Chargement** : dans une base qui a déjà le schéma (créée par les scripts `database/`, par
    exemple), aux tables **vides** et aux séquences **jamais utilisées**. Les `id` générés sont alors
    exactement ceux d'origine (1 à n dans l'ordre du fichier), et les séquences se retrouvent recalées.
  - **Vérifié** le 2026-12-16 : contenu identique à la sauvegarde, `id` compris, et mêmes valeurs de
    séquences.
  - **Sinon**, les `id` générés sont décalés : les clés étrangères, écrites en dur, visent de mauvaises
    lignes ou échouent, et `photo.entite_id`, qu'aucune contrainte ne contrôle, serait faux sans erreur.
  - Une ligne en erreur fait échouer l'insertion de toute sa table.
- **Contenu sensible** : données personnelles du clergé et empreintes de mots de passe. `dataExport/`
  n'est pas exclu par `.gitignore`.

**Scripts SQL de `database/`** : ils sont copiés par `database/Dockerfile` dans
`/docker-entrypoint-initdb.d`, donc exécutés par ordre alphabétique, **uniquement à la création du
volume** `eem-postgres-data`. Après une modification d'un script : `docker compose down -v` puis
`up -d --build`.

| Fichier | Plage | Contenu |
|---|---|---|
| `001-init.sql` | 0xx — initialisation | Extensions `postgis` (types `GEOMETRY`) et `unaccent` (recherche sans accents) |
| `002-table.sql` | 0xx — tables | `role`, `clerge`, `diocese`, `region`, `district`, `paroisse`, `eglise`, `horaire_culte`, `type_ressource`, `ressource`, `utilisateur`, `contribution`, `photo` ; contraintes `fk_<table>_<cible>` en bas de chaque `CREATE TABLE` ; colonne `etat` (`ck_<table>_etat`) sur `clerge` et les tables de la hiérarchie et des ressources ; `role.niveau` NOT NULL, UNIQUE, `>= 1` (1 = le plus haut) |
| `003-technique.sql` | 0xx — tables techniques | Historique des imports : `import_job`, `import_fichier`, `import_erreur` ; un seul import actif (`uk_import_job_actif`), une ligne par erreur identique (`uk_import_erreur`, `NULLS NOT DISTINCT`). Idempotent (`IF NOT EXISTS`) : peut aussi être lancé à la main sur une base existante ([module-import.md](module-import.md)) |
| `300-index.sql` | 3xx — index | Index polymorphes (`photo`, `contribution`), index des clés étrangères hiérarchiques, index GIST sur `carte_qgis` et `eglise.localisation`, index partiels `idx_<table>_responsable_actif` (`WHERE etat = 1`) |
| `400-data.sql` | 4xx — données | Jeu de démonstration : 6 rôles (Évêque 1 … Katekista 5, Diacre 6 ; id = niveau, numérotation des fichiers d'import), 8 membres du clergé, 2 diocèses, 2 régions, 2 districts, 2 paroisses, 2 églises localisées, horaires de culte, 2 types de ressource, 1 ressource, 7 comptes de test ; recalage des séquences (`setval`) |

**Responsables et comptes de test de `400-data.sql`** (un compte par responsable, mot de passe commun
donné en commentaire dans le fichier) :

| Clergé | Rôle (niveau) | Responsable de | Compte |
|---|---|---|---|
| 1 | Évêque (5) | diocèse 1 | `eveque.antananarivo` |
| 2 | Évêque (5) | diocèse 2, région 2 | `eveque.toamasina` |
| 6 | Archidiacre (4) | région 1 | `archidiacre.analamanga` |
| 3 | Doyen (3) | district 1, église 1, ressource 1 | `doyen.tana` |
| 4 | Doyen (3) | district 2, paroisse 2 | `doyen.toamasina` |
| 7 | Presbytère (2) | paroisse 1 | `presbytere.saintjoseph` |
| 5 | Katekista (1) | église 2 | `katekista.saintetherese` |
| 8 | Katekista (1) | rien | aucun (pour tester la suppression d'un clergé et `/register`) |

La ressource 1 (église 1) rend `DELETE /api/eglises/1` impossible (`409`) tant qu'elle est active. Ces
données ne sont chargées que sur une base neuve : `docker compose down -v` puis `up` (le `-v` efface
le volume, donc toutes les données existantes).

**Migrations pour une base existante** (`backoffice/migrations/`, appliquées à la main) :

| Fichier | Effet |
|---|---|
| `V2__sprint2_geographie_statistiques.sql` | `carte_qgis` passe de `VARCHAR` (chemin d'un `.qgz`) à `GEOMETRY(Polygon, 4326)` pour `diocese`, `district` et `paroisse` (anciennes valeurs remplacées par `NULL`) ; ajout de `region.carte_qgis` ; index GIST et index des clés étrangères ; extension `unaccent`. Idempotent |
| `V2__sprint2_geographie_statistiques_rollback.sql` | Annulation : suppression des index, retour de `carte_qgis` en `VARCHAR(255)` vide. Les polygones importés sont perdus |
| `V3__sprint3_rbac.sql` | Colonne `etat` (1 / -1, défaut 1, `CHECK`) sur les 7 tables et index partiels des responsables actifs. Remplacement de Admin / Curé / Diacre par les 5 rôles de niveau, chaque clergé recevant le rôle de sa plus haute responsabilité active. `role.niveau` NOT NULL, UNIQUE, entre 1 et 5. Idempotent : les rôles ne sont remplacés que si `Admin` existe |
| `V3__sprint3_rbac_rollback.sql` | Annulation : retrait de `etat` (les lignes supprimées redeviennent visibles), retour à Admin / Curé / Diacre par correspondance de niveau (approximatif) |
| `V4__sprint4_roles.sql` | Rôles alignés sur le fichier d'import du clergé : `ck_role_niveau` de 0 à 5 ; renumérotation `id = 6 - niveau` de `role` et de `clerge.role_id` (chaque clergé garde son niveau) ; ajout de Diacre (id 6, niveau 0). Idempotent : la renumérotation n'a lieu que si l'id 1 est encore Katekista |
| `V4__sprint4_roles_rollback.sql` | Annulation : les Diacres perdent leur rôle (`role_id = NULL`), retour à `id = niveau`, `ck_role_niveau` de 1 à 5 |
| `V5__sprint4_niveaux.sql` | Échelle des niveaux inversée : `niveau = 6 - niveau` (Évêque 1 … Katekista 5, Diacre 6, soit niveau = id), en deux étapes à cause de `uk_role_niveau` ; `ck_role_niveau` devient `niveau >= 1`. Chaque clergé garde les mêmes droits. Idempotent : l'inversion n'a lieu que si l'Évêque a encore le niveau 5 |
| `V5__sprint4_niveaux_rollback.sql` | Annulation : retour à l'échelle V4 (5 à 0), `ck_role_niveau` de 0 à 5. Refusée (exception) tant qu'un rôle de niveau supérieur à 6 existe |
| `V6__sprint4_ressource_rattachement_facultatif.sql` | `ressource.eglise_id` et `ressource.type_id` deviennent facultatifs (`DROP NOT NULL`, clés étrangères conservées). Idempotent |
| `V6__sprint4_ressource_rattachement_facultatif_rollback.sql` | Annulation (`SET NOT NULL`). Refusée (exception) tant qu'une ressource n'a pas d'église ou de type |

À appliquer dans l'ordre V2, V3, V4, V5 puis V6. V2 et V3 testés le 2026-11-20, V4 le 2026-12-15, sur une base
neuve et sur une base à l'ancien schéma : migration, réexécution, rollback, puis nouvelle migration. V5
testée le 2026-12-15 sur une base neuve : rollback, migration, réexécution, rollback refusé avec un rôle
de niveau 7. V6 testée le 2026-12-15 sur une base neuve : rollback, migration, réexécution, rollback
refusé avec une ressource sans église.

## Décisions techniques et raisons

- **Schéma géré par des scripts SQL**, pas par Hibernate : `database/` construit une base neuve et
  `backoffice/migrations/` fait évoluer une base existante. Toute modification de schéma touche donc
  ces deux endroits ([stack-technique.md, « Règles pour Claude »](stack-technique.md)).
- **SRID 4326 (WGS 84) partout** : limites et localisations sont dans le même système, donc les
  requêtes spatiales ne font aucune transformation (commentaire de la migration V2).
- **Port hôte 5434** pour la base : 5432 est pris par le PostgreSQL local et 5433 par une autre stack
  (commentaire de `docker-compose.yml`).
- **Healthcheck `pg_isready -h localhost`** : la base n'est annoncée prête qu'une fois les scripts
  `database/` exécutés, donc le backend ne démarre pas sur une base vide.
- **Scripts SQL et sources copiés dans les images, pas montés** (2026-12-16) : Docker Desktop (Linux)
  ne partage pas les dossiers hors de sa liste de partage, comme ce projet sur un disque externe sous
  `/run/media`. Un tel montage arrive **vide**, sans erreur : le backend ne trouvait pas son `pom.xml`
  (« No plugin found for prefix 'spring-boot' »), et la base était créée sans table. Le contexte de
  build, lui, est envoyé par l'API Docker et fonctionne partout. Ce choix coûte le rechargement à chaud
  du code.
- **Valeurs locales dans `application.properties`** et valeurs Docker par variables d'environnement :
  le lancement hors Docker reste possible sans `.env`.

## État actuel connu

- Sprints 1 (CRUD, authentification) et 2 (géographie, tableau de bord) livrés. Sprint 3, côté back-office :
  droits par niveau et par périmètre de responsable, et suppression logique
  ([securite-authentification.md](securite-authentification.md)). Une base existante doit recevoir
  la migration V3.
- Documentation d'API Swagger/OpenAPI (springdoc, depuis le 2026-11-20) : Swagger UI sur
  `http://localhost:8084/swagger-ui.html` et spec JSON sur `/v3/api-docs`, en accès public. Les 57
  endpoints sont annotés ; pour tester une écriture, utiliser le bouton « Authorize » avec un jeton de
  `POST /api/auth/login`. Configuration : `config/OpenApiConfig.java`
  ([securite-authentification.md](securite-authentification.md) pour l'accès,
  [conventions-code.md](conventions-code.md) pour la convention d'annotation).
- Aucun profil Spring (`dev`/`prod`).

## Écarts connus avec le code / dette identifiée

- **Secrets en clair** dans `application.properties` (mot de passe PostgreSQL, `jwt.secret`), alors
  qu'un `.env` existe pour Docker. Le même secret est recopié dans `JwtServiceTest`.
- **`ddl-auto=update`** alors que le schéma est géré par les scripts SQL : Hibernate peut modifier la
  base en dehors de `database/` et `migrations/`. Exemple : sur une base sans V3, il ajoute lui-même la
  colonne `etat` (défaut 1, grâce à `@ColumnDefault`), mais ni les contraintes ni les nouveaux rôles.
  V3 reste donc nécessaire.
- Dans `400-data.sql`, `contribution` et `photo` n'ont aucune donnée.
- **`400-data.sql` entièrement commenté dans la copie de travail** (constaté le 2026-12-15) : une base
  neuve n'a ni rôles, ni jeu de démonstration, ni compte. Personne ne peut alors se connecter pour lancer
  le premier import : `/api/auth/register` exige un clergé existant. Un premier compte de niveau 1 est
  à prévoir ([securite-authentification.md](securite-authentification.md)). Les descriptions de
  `400-data.sql` ci-dessus restent celles du jeu commenté.
- **Comptes de test au mot de passe connu dans `400-data.sql`** : ils sont créés sur toute base neuve,
  y compris en production. Aucun profil ne les sépare des données de démonstration.
- Les autres écarts de style sont listés dans [conventions-code.md §15](conventions-code.md).
- Swagger UI et `/v3/api-docs` sont actifs sans condition (aucun profil) ; springdoc conseille de les
  désactiver en production (`springdoc.api-docs.enabled=false`, `springdoc.swagger-ui.enabled=false`).

## Dernière mise à jour

2026-12-16 — `dataExport/data.sql` : données de la sauvegarde en `INSERT` seuls (un par table, sans `id`) et conditions de chargement.

2026-12-16 — Sauvegardes de la base Docker dans `dataExport/` (création, restauration, contenu sensible).

2026-12-16 — Docker : scripts SQL (`database/Dockerfile`) et sources du backend copiés dans les images au lieu d'être montés (Docker Desktop ne partage pas le disque externe) ; plus de rechargement à chaud.

2026-12-15 — Migration V6 (ressource : église et type facultatifs) ; `002-table.sql` aligné ; écart : `400-data.sql` entièrement commenté.

2026-12-15 — Limites multipart de l'import généralisé (2 Mo par fichier, 25 Mo par requête).

2026-12-15 — Script `003-technique.sql` (tables d'historique des imports), exécuté après `002-table.sql`.

2026-12-15 — Migration V5 (échelle des niveaux inversée : Évêque 1 … Diacre 6) ; `002-table.sql` (`niveau >= 1`) et `400-data.sql` alignés.

2026-12-15 — Migration V4 (rôles Évêque 1 … Diacre 6, niveaux 5 à 0) ; `002-table.sql` et `400-data.sql` alignés.

2026-12-09 — Documentation déplacée de `hdoc/` vers `backoffice/docs/` ; contexte métier et planning dans `roadmap/`.

2026-11-22 — `400-data.sql` : clergés 6 à 8, ressources, 7 comptes de test (tableau des responsables).

2026-11-20 — Migration V3 (RBAC, `etat`), scripts `database/` mis à jour, état du sprint 3, 57 endpoints.

2026-11-20 — Swagger/OpenAPI disponible (springdoc) : URL et accès dans « État actuel connu ».

2026-11-20 — Création du fichier (système documentaire initial).
