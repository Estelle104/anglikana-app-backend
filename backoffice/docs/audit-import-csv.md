# Audit — Import CSV du clergé (sprint 4)

> ⚠️ **DOCUMENT TEMPORAIRE** — rédigé le 2026-12-14, révisé le 2026-12-15. Conservé jusqu'à
> l'implémentation (D11), puis supprimé ou intégré à `backoffice/docs/analyse/`. Il ne fait pas partie
> du système documentaire de référence : ni INDEX ni CHANGELOG.

---

## 1. Objet et périmètre

**Objectif** : fixer les règles de l'import CSV du **clergé**. Le seul fichier à importer est
`data/data.csv`. Il sert **uniquement** à insérer des lignes dans la table `clerge`, et rien d'autre.

La roadmap ([ACA_Project.md](../../roadmap/ACA_Project.md), sprint 4, point 9) cite d'autres imports
(diocèses, régions…). Ils sont **hors du périmètre** de cet audit.

**Lus** : `CLAUDE.md`, [analyse/INDEX.md](analyse/INDEX.md), [module-clerge.md](analyse/module-clerge.md),
[conventions-code.md](analyse/conventions-code.md), [`002-table.sql`](../../database/002-table.sql),
[`400-data.sql`](../../database/400-data.sql), [`V3__sprint3_rbac.sql`](../migrations/V3__sprint3_rbac.sql),
`ClergeController`, `AuthController`, `SecurityConfig`, `CustomUserDetailsService`.

**Périmètre** : audit seulement, pour l'import lui-même. La table `role` a été renumérotée dans la même
tâche (§3.2) ; le code de l'import n'est pas écrit.

> 🔒 **Confidentialité.** `data/data.csv` contient des données personnelles réelles et est exclu du
> dépôt (`data/**` dans `.gitignore`). Cet audit ne cite aucune valeur : seulement des numéros de
> ligne (en-tête = ligne 1) et la colonne `id`.

---

## 2. Description du fichier source

| Paramètre | Valeur |
|---|---|
| Encodage | UTF-8, sans BOM |
| Séparateur | `,` (une valeur contenant une virgule est entre guillemets, RFC 4180) |
| Fins de ligne | LF, pas de saut de ligne après la dernière ligne |
| En-tête | `id,nom,prenom,date_naissance,hierarchie,telephone,email,role_id` |
| Volume | 87 lignes de données (≈ 6 Ko) |

Chaque colonne du fichier correspond à la colonne de même nom de `clerge` :

| Colonne CSV | Colonne `clerge` | Type en base | Contrainte en base |
|---|---|---|---|
| `id` | `id` | `SERIAL` | clé primaire générée |
| `nom` | `nom` | `VARCHAR(100)` | `NOT NULL` |
| `prenom` | `prenom` | `VARCHAR(100)` | — |
| `date_naissance` | `date_naissance` | `DATE` | — |
| `hierarchie` | `hierarchie` | `VARCHAR(100)` | — |
| `telephone` | `telephone` | `VARCHAR(30)` | — |
| `email` | `email` | `VARCHAR(150)` | — |
| `role_id` | `role_id` | `INT` | `fk_clerge_role` → `role(id)` |
| *(absente)* | `etat` | `SMALLINT` | défaut **1** (actif) : valeur de toute ligne importée |

`clerge` n'a aucune contrainte d'unicité : la base ne protège pas contre les doublons.

---

## 3. Constats

### 3.1 Anomalies de format

| Ligne(s) | `id` | Colonne | Constat | Traitement |
|---|---|---|---|---|
| 2, 9, 53, 57, 58 / 36 | 1, 8, 52, 56, 57 / 35 | `nom` / `prenom` | Espaces en tête ou en fin | Normalisation |
| 3, 9, 15, 22, 28, 33, 39, 51, 61, 66, 73 | 2, 8, 14, 21, 27, 32, 38, 50, 60, 65, 72 | `hierarchie` | « Doyen » suivi d'un espace | Normalisation |
| 42, 43 | 41, 42 | `telephone` | Espace en fin | Normalisation |
| 9 | 8 | `email` | Virgule à la place du point | **Erreur** |
| 72 | 71 | `telephone` | 9 chiffres, préfixe hors `03X` | **Erreur** |
| 27 | 26 | `prenom` | Vide | Accepté (D5) |
| 58 | 57 | `telephone` | Vide | Accepté (D4) |
| 65 | 64 | `prenom` | Casse irrégulière | Signalé, non corrigé |
| toutes | — | `date_naissance` | Vide partout | Nul |
| 42 lignes | — | `email` | Vide | Nul |

Aucun doublon interne (nom + prénom, téléphone, e-mail).

### 3.2 Rôles : fichier et base désormais alignés

**Correction à la source (2026-12-15)** : les deux Diacres dont le `role_id` valait `0` (lignes 24 et
70, `id` 23 et 69) ont reçu `role_id = 6`, comme les 16 autres.

**Table `role` renumérotée (2026-12-15)** pour suivre la numérotation du fichier (`id = 6 - niveau`) :
`002-table.sql` (`ck_role_niveau` de 0 à 5), `400-data.sql` (rôles et `role_id` du jeu de test), et
migration [`V4__sprint4_roles.sql`](../migrations/V4__sprint4_roles.sql) avec son rollback pour les
bases existantes. Chaque clergé déjà en base garde le même niveau.

| `role_id` | Rôle (`role.nom`) | Niveau | Lignes du CSV (`hierarchie` identique) |
|---|---|---|---|
| 1 | Évêque | 5 | 1 |
| 2 | Archidiacre | 4 | 2 |
| 3 | Doyen | 3 | 11 |
| 4 | Presbytère | 2 | 55 |
| 5 | Katekista | 1 | 0 |
| 6 | Diacre | 0 (aucun droit d'administration) | 18 |

Après normalisation, `hierarchie` est égale à `role.nom` sur les 87 lignes.

**Colonne `id`** : de 1 à 87, elle entre en collision avec les `id` existants (1 à 8 dans le jeu de test).
Elle est ignorée (D3).

### 3.3 Résultat attendu sur le fichier actuel

L'import est **rejeté en entier** (`422`) pour deux erreurs (lignes 9 et 72) ; rien n'est écrit. Une fois
ces deux lignes corrigées à la source, il crée 87 membres du clergé, tous avec `etat = 1`.

---

## 4. Socle transverse (règles conservées)

### 4.1 Sécurité

- Accès vérifié **avant** toute lecture du fichier (`@LevelRequired(5)`).
- Contrôles d'entrée : fichier présent et non vide, extension `.csv`, taille ≤ 1 Mo (D10), décodage UTF-8
  strict (un octet invalide → `400`). Le `Content-Type` envoyé par le client ne prouve rien.
- Fichier lu en mémoire, **jamais stocké**.
- Messages d'erreur et logs : ligne, colonne et règle attendue, **jamais la valeur**.
- Plafonds : nombre de lignes par fichier, nombre d'erreurs détaillées renvoyées (le total réel est indiqué).
- L'`id` du fichier n'est jamais inséré : la clé est générée par la base.

### 4.2 Fiabilité

- Verrou applicatif `pg_advisory_xact_lock` dans la transaction d'écriture, puis **nouvelle vérification
  des doublons** avant d'écrire : deux imports simultanés sont sérialisés.
- Risque résiduel accepté : une création unitaire concurrente par le CRUD ne prend pas ce verrou.
- Traitement synchrone : 87 lignes, moins d'une seconde.
- Requêtes natives : filtre `etat = 1` (`conventions-code.md` §13).

### 4.3 Tout ou rien

1. Validation complète sans écriture : toutes les lignes sont contrôlées, même après une erreur.
2. Au moins une erreur → `422` + rapport ; rien n'est écrit.
3. `simulation=true` → validation seule, `200` + rapport ; rien n'est écrit.
4. Sinon une seule transaction : verrou, nouvelle vérification, écriture. Toute exception annule tout.

### 4.4 Vérification des données

| Niveau | Contrôle | Réponse |
|---|---|---|
| Structure | En-tête présent, les 8 colonnes attendues présentes, aucune inconnue, aucune répétée | `400` texte |
| Structure | Nombre de champs par ligne = 8 ; guillemets équilibrés | `422` (ligne) |
| Valeur | Obligatoire, type, format, longueur maximale en base, liste fermée | `422` (ligne) |
| Doublon interne | Même clé sur deux lignes : chaque ligne concernée est signalée | `422` (ligne) |
| Doublon en base | Clé déjà présente parmi les lignes actives (`etat = 1`) : **refus**, jamais de mise à jour | `422` (ligne) |
| Référence | `role_id` existant ; `hierarchie` égale à son `role.nom` | `422` (ligne) |

Les erreurs sont regroupées par (colonne, règle), avec les lignes en plages (`2-15,17`). Une ligne vide en
fin de fichier est ignorée.

### 4.5 Normalisation et rejet

- **Normalisation** (pas une erreur) :
  - espaces en tête et en fin supprimés ;
  - espaces multiples réduits ;
  - valeur vide → `null` ;
  - téléphone mis au format `+261 3X XX XXX XX` (D4).
- **Tout le reste est une erreur** : aucune correction devinée. Le fichier se corrige à la source.
- Comparaisons (doublons, `hierarchie`) sur une forme normalisée : minuscules, sans accents, espaces
  réduits (`lower(unaccent(trim(...)))`).

---

## 5. Règles de l'import

Route proposée : `POST /api/clerges/imports` (multipart `fichier`, `simulation`), `@LevelRequired(5)`,
Swagger complet (`CLAUDE.md` §3.1).

| Colonne | Règle |
|---|---|
| `id` | Exigée dans l'en-tête, valeur ignorée (D3) |
| `nom` | Obligatoire, ≤ 100 |
| `prenom` | Facultatif, ≤ 100 (D5) |
| `date_naissance` | Facultative ; `dd/MM/yyyy`, date valide, pas dans le futur (D8) |
| `hierarchie` | Obligatoire, ≤ 100 ; **égale au `role.nom` du `role_id`** après normalisation, sinon erreur ; stockée sous la forme canonique de `role.nom` |
| `telephone` | Facultatif ; mobile malgache, stocké au format `+261 3X XX XXX XX` (D4) |
| `email` | Facultatif ; format `local@domaine.tld`, ≤ 150, en minuscules |
| `role_id` | **Obligatoire**, entier, rôle existant (1 à 6), utilisé tel quel (D1, D2) |
| `etat` | Absente du fichier ; 1 par défaut |

Doublons : (nom, prénom) **ou** téléphone **ou** e-mail (D6). Les membres supprimés (`etat = -1`) sont
ignorés : la ligne est créée (D7).

---

## 6. Contrat de réponse et placement dans le code

| Code | Cas | Corps |
|---|---|---|
| `200` | Import écrit, ou simulation valide | `ImportRapportDTO` |
| `400` | Fichier absent ou vide, extension, encodage, en-tête non conforme | `text/plain` |
| `403` | Jeton absent ou niveau 5 requis | vide |
| `413` | Fichier au-dessus de 1 Mo | `text/plain`. À vérifier par test : `/error` n'étant pas public, la réponse pourrait être `403` |
| `422` | Au moins une ligne invalide | `ImportRapportDTO` avec `erreurs` |

- `ImportRapportDTO` : `lignesLues`, `lignesCreees`, `simulation`, `nombreErreurs`, `erreurs` (liste plafonnée).
- `ImportErreurDTO` : `colonne`, `regle` (sans la valeur), `lignes` (plages), `occurrences`.

| Élément | Emplacement proposé |
|---|---|
| Socle (entrée, lecture, erreurs, simulation, transaction, verrou) | `service/ImportCsvService.java` |
| Règles du clergé | `service/ClergeImportHandler.java` |
| Rapport | `dto/ImportRapportDTO.java`, `dto/ImportErreurDTO.java` |
| Endpoint | Méthode `importer` dans `ClergeController` |
| Lecture CSV | `org.apache.commons:commons-csv`, version explicite |
| Configuration | `spring.servlet.multipart.*` à 1 Mo |

Le handler **ne réutilise pas** `ClergeController.appliquerDTO`, qui met un rôle inconnu à `null` sans
erreur.

---

## 7. Écarts et risques avec l'existant

| Risque | Gravité | Détail |
|---|---|---|
| **Rôles importés et inscription publique** | 🔴 | `POST /api/auth/register` est public (choix confirmé, D18) et lie un compte à **n'importe quel** clergé actif par son `id`. Le compte hérite de son niveau. Après l'import, n'importe qui peut ainsi obtenir le **niveau 5** en se liant à l'Évêque, ou un niveau de 2 à 4 en se liant à l'un des 68 autres responsables. Le niveau 5 ouvre tout ce qui est protégé par `@LevelRequired(5)` (CRUD du clergé et des diocèses, comptes, import QGIS, cet import) |
| **Rôle sans responsabilité** | 🟠 | La règle V3 donnait à chaque clergé le rôle de sa plus haute responsabilité réelle. Désormais le rôle vient du fichier : un clergé peut avoir un niveau sans aucune responsabilité. Son niveau compte pour `@LevelRequired`, son périmètre reste vide |
| **Lecture publique** | 🟠 | `GET /api/clerges` est public : téléphones et e-mails deviennent lisibles sans jeton (D9 = 3, décision reportée) |
| CRUD moins strict | 🟠 | Le CRUD ne valide ni `nom` ni e-mail, et accepte un rôle inconnu |
| Jeu de test | 🟠 | `400-data.sql` (8 clergés fictifs, comptes de test) ne doit pas coexister avec les données réelles en production |

Ces écarts sont signalés, non corrigés.

---

## 8. Décisions retenues

| Décision | Choix |
|---|---|
| D1 — Source du rôle | `role_id` du fichier utilisé tel quel ; table `role` renumérotée pour lui correspondre |
| D2 — Diacre | Rôle `id` 6, niveau 0 (aucun droit d'administration) |
| D3 — Colonne `id` | Exigée dans l'en-tête, valeur ignorée |
| D4 — Téléphone | Facultatif ; s'il est rempli, format contrôlé puis normalisé en `+261 3X XX XXX XX` |
| D5 — Prénom | Facultatif |
| D6 — Clé de doublon | (nom, prénom), téléphone ou e-mail |
| D7 — Membre supprimé (`etat = -1`) | Ignoré : la ligne est créée |
| D8 — Format de date | `dd/MM/yyyy` |
| D9 — Lecture publique | Décider plus tard ; consigné comme risque (§7) |
| D10 — Plafond | 1 Mo |
| D11 — Suite de l'audit | Gardé jusqu'à l'implémentation |
| D12 — Cohérence `hierarchie` / `role_id` | Contrôlée ; une incohérence bloque l'import |
| D18 — Inscription | Reste publique ; consigné comme risque (§7) |

Aucune décision ouverte.
