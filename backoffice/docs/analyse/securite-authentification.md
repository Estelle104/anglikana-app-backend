# Sécurité et authentification

## Vue d'ensemble

L'authentification est **sans état, par JWT** (Spring Security 7, JJWT 0.12). Un utilisateur se
connecte par `POST /api/auth/login` et reçoit un jeton à envoyer ensuite dans
`Authorization: Bearer <jeton>`.

Depuis le sprint 3 (branche `features/sprint-3-RBAC`), les droits viennent du **membre du clergé** lié au
compte. Il n'y a plus de rôle ADMIN :

- **niveau** du rôle du clergé (`role.niveau`), en échelle inversée depuis la migration V5 : 1 Évêque
  (diocèse, administrateur), 2 Archidiacre (région), 3 Doyen (district), 4 Presbytère (paroisse),
  5 Katekista (église), 6 Diacre. Plus le niveau est grand, plus l'accès est restreint ; un compte sans
  rôle n'a aucun niveau ;
- **périmètre** : les entités dont le clergé est le responsable (`responsable_id`) et toute leur
  descendance. Un responsable a le CRUD complet sur ce périmètre, son entité comprise.

Les contrôles sont portés par trois annotations de méthode : `@LevelRequired`, `@NeedAuthorisation` et
`@CascadeAuthorised`. Les lectures `GET /api/**` restent publiques (application mobile), sauf le tableau
de bord et `/api/moi`.

## Structure / composants

**`config/SecurityConfig`** (`@EnableWebSecurity`, `@EnableMethodSecurity`) :

| Élément | Comportement |
|---|---|
| CSRF | désactivé |
| Session | `SessionCreationPolicy.STATELESS` |
| `POST /api/auth/login`, `POST /api/auth/register`, `POST /api/auth/logout` | `permitAll` |
| `OPTIONS /**` | `permitAll` (requêtes préliminaires CORS) |
| `GET /api/tableau-bord`, `/api/tableau-bord/**`, `/api/moi` | `authenticated`, déclarées avant la règle suivante |
| `GET /api/**` | `permitAll` |
| `/v3/api-docs/**`, `/swagger-ui/**`, `/swagger-ui.html` | `permitAll` (Swagger, hors de `/api`) |
| Toute autre requête (dont `/error`) | `authenticated` |
| Filtre | `JwtAuthenticationFilter` ajouté avant `UsernamePasswordAuthenticationFilter` |
| `PasswordEncoder` | `BCryptPasswordEncoder` |
| `DaoAuthenticationProvider` | construit avec `CustomUserDetailsService` + BCrypt |
| CORS (`corsConfigurationSource`) | origines `http://localhost:*` et `http://127.0.0.1:*`, méthodes `GET POST PUT PATCH DELETE OPTIONS`, en-têtes `Authorization Content-Type Accept`, `allowCredentials=true` |

**`config/JwtAuthenticationFilter`** (`OncePerRequestFilter`) :

1. sans en-tête `Authorization: Bearer …`, la requête continue sans authentification ;
2. sinon, `JwtService.extractUsername(token)` lit le sujet ;
3. si un sujet est trouvé et que le contexte est vide, l'utilisateur est rechargé par
   `CustomUserDetailsService`, et le jeton est vérifié par `isTokenValid` ;
4. si le jeton est valide **et le compte actif** (`isEnabled`), un `UsernamePasswordAuthenticationToken`
   portant l'`UtilisateurConnecte` est placé dans le `SecurityContext`. Un compte désactivé reste
   anonyme, même avec un jeton encore valide.

Le compte est rechargé à chaque requête : un changement de responsable ou de rôle s'applique tout de
suite, sans nouveau jeton.

**`service/JwtService`** (`@Service`) :

| Méthode | Rôle |
|---|---|
| `generateToken(username, role)` | Jeton signé HMAC : `sub` = nom d'utilisateur, claim `role`, `iat`, `exp` = maintenant + `jwt.expiration` |
| `extractUsername` / `extractRole` | Lecture du claim ; `null` si le jeton est invalide ou expiré |
| `extractExpiration` | Expiration ; `new Date(0)` si le jeton est expiré, `null` s'il est invalide |
| `isTokenValid(token, username)` | Sujet identique et jeton non expiré |
| `isTokenExpired` | `true` si l'expiration est absente ou passée |

La clé est construite par `Keys.hmacShaKeyFor(secret.getBytes(UTF_8))` à partir de `jwt.secret`
(`@Value`).

**`service/CustomUserDetailsService`** (`UserDetailsService`, `@Transactional(readOnly = true)`) renvoie
un `security/UtilisateurConnecte` :

- charge l'`Utilisateur` par `UtilisateurRepository.findByNomUtilisateur`, ou lève
  `UsernameNotFoundException` ;
- charge le clergé actif et son rôle par `ClergeRepository.findAvecRoleById` (`left join fetch`) ;
- `niveau` = `role.niveau`, ou `UtilisateurConnecte.SANS_NIVEAU` (`Integer.MAX_VALUE`) sans clergé ou
  sans rôle ; `roleNom` = `role.nom` ;
- le compte est désactivé si `actif = false` ou si son clergé est supprimé (`etat = -1`).

**`security/UtilisateurConnecte`** (`UserDetails`) : `nomUtilisateur`, `motDePasse`, `actif`,
`clergeId`, `niveau`, `roleNom`. Autorité unique : `NIVEAU_<n>`. `getNiveauRole()` renvoie le niveau à
exposer dans les réponses (`login`, `/api/moi`) : `null` pour `SANS_NIVEAU`.

**Annotations** (`security/`, sur les méthodes des contrôleurs) :

| Annotation | Règle |
|---|---|
| `@LevelRequired(n)` | `niveau <= n` (1 = le plus haut). `LevelRequired.TOUT_COMPTE` (`Integer.MAX_VALUE`) accepte tout compte connecté et actif, même sans rôle |
| `@NeedAuthorisation(entity = …, id = "#…")` ou `(entityExpression = "#niveau", id = "#…")`, répétable | le clergé du compte est le `responsable_id` de l'entité ciblée. `entity` est une valeur de `EntiteProtegee` (`DIOCESE` … `EGLISE`, `RESSOURCE`) ; `entityExpression` et `id` sont des expressions SpEL sur les paramètres |
| `@CascadeAuthorised` | `@NeedAuthorisation` accepte aussi le responsable d'un **ancêtre** de l'entité |

Toutes les conditions d'une méthode doivent être remplies. Réponses :

- `403` : compte anonyme ou désactivé, niveau insuffisant, `id` nul, code d'entité inconnu, ou entité
  hors du périmètre ;
- `404` : entité ciblée introuvable ou supprimée. `EntiteIntrouvableException` est traduite par
  `AutorisationExceptionHandler` (`@RestControllerAdvice`).

**Mise en œuvre** :

- `config/MethodSecurityConfig` enregistre un `AuthorizationManagerBeforeMethodInterceptor`
  (`@Role(ROLE_INFRASTRUCTURE)`). Son pointcut porte sur les trois annotations, et il est ordonné juste
  après `@PreAuthorize` ;
- `security/PerimetreAuthorizationManager` lit les annotations et évalue le SpEL
  (`MethodBasedEvaluationContext`) ;
- `security/AutorisationService` porte les règles : `estResponsable`, `aLeNiveau`, `racines`,
  `dioceses`. `verifier(entite, id, cascade)` sert aux contrôles faits dans le code, pour le
  rattachement à un nouveau parent ;
- `repository/PerimetreRepository` (SQL natif, lignes actives seulement) :
  - `chaineResponsables(entite, id)` : responsables de l'entité puis de ses ancêtres. Vide si
    l'entité est introuvable ;
  - `racines(clergeId)` : entités dont le clergé est responsable, sans celles qui sont déjà sous une
    autre de ses racines (ressources exclues). Réutilise la CTE `PERIMETRE`
    ([module-tableau-bord.md](module-tableau-bord.md)).

**`controller/MoiController`** : `GET /api/moi` (`@LevelRequired(LevelRequired.TOUT_COMPTE)`, tout
compte connecté, même sans rôle). Il renvoie `ProfilDTO { nomUtilisateur, clerge, role, niveau, racines }`
(`niveau` à `null` sans rôle) : c'est le point d'entrée du back-office pour un responsable. `200` ;
`403` sans jeton.

**`controller/AuthController`** (`/api/auth`) :

| Verbe | Route | Corps | Réponses |
|---|---|---|---|
| `POST` | `/login` | `LoginRequest { nomUtilisateur, motDePasse }` | `200 LoginResponse { token, nomUtilisateur, role, niveau }` (`role` = nom du rôle, ex. `Doyen` ; `niveau` de 1 à 6, `null` sans rôle) ; `401` texte si identifiants incorrects ou compte désactivé |
| `POST` | `/register` | `RegisterRequest { nomUtilisateur, motDePasse, clergeId }` | public : `201` texte ; `409` si le nom existe déjà ; `400` si le clergé est introuvable ou supprimé |
| `POST` | `/logout` | — | `200` texte : le serveur ne fait rien, le client supprime son jeton |

`register` encode le mot de passe en BCrypt, crée le compte avec `actif = true` et le rattache au clergé.

**`controller/TestController`** (`/api/test`) : routes de démonstration du sprint 1.
`GET /protected` renvoie le nom et l'autorité. `GET /admin-only` exige `@LevelRequired(1)`. La route
`/protected` est publique par la règle `GET /api/**`, mais exige un jeton **en pratique**. Sans jeton,
le paramètre `Authentication` vaut `null` et `authentication.getName()` lève une
`NullPointerException`. La requête est alors redirigée vers `/error`, qui n'est pas public, et la
réponse est `403` (constaté le 2026-11-20).

**Swagger** (`config/OpenApiConfig`) : déclare le schéma de sécurité `bearerAuth` (HTTP `bearer`,
format `JWT`), sans exigence globale. Chaque méthode protégée porte
`@SecurityRequirement(name = OpenApiConfig.BEARER_SECURITY_SCHEME)` : Swagger UI affiche un cadenas
sur ces seules routes, et le bouton « Authorize » envoie le jeton saisi dans `Authorization: Bearer`.

**Modèle de données** :

- `utilisateur` (`nom_utilisateur` unique, `mot_de_passe` BCrypt, `actif`, `clerge_id` unique) ;
- `utilisateur.clerge_id` → `clerge` (un compte au plus par membre du clergé) ;
- `clerge.role_id` → `role` (`nom`, `niveau` NOT NULL, UNIQUE, `>= 1`, `description`).

Rôles fournis par `400-data.sql` et par les migrations V4 et V5 (id = niveau, numérotation des fichiers
d'import) : `Évêque` (1) … `Katekista` (5), `Diacre` (6). D'autres rôles peuvent s'ajouter au-delà de 6
([entites-sans-api.md](entites-sans-api.md)).

**Contrôle d'accès par méthode** (aucun `@PreAuthorize` ne subsiste) :

| Opération | Annotations |
|---|---|
| Créer un enfant (région, district, paroisse, église, ressource) | `@NeedAuthorisation(entity = <parent>, id = "#dto.<parent>Id") @CascadeAuthorised` |
| Modifier ou supprimer une entité ou une ressource | `@NeedAuthorisation(entity = <entité>, id = "#id") @CascadeAuthorised` (diocèse : sans cascade, il n'a pas d'ancêtre) |
| Changer de parent lors d'un `PUT` | en plus, `AutorisationService.verifier(<parent>, <nouveauId>, true)` dans le contrôleur |
| Créer un diocèse, CRUD du clergé, import généralisé (`POST`/`GET /api/imports…`, [module-import-jobs.md](module-import-jobs.md)), `PUT /api/geographie/{niveau}/limites`, `GET /api/test/admin-only` | `@LevelRequired(1)` |
| `GET /api/tableau-bord/{niveau}/{id}` et `/statistiques` | `@NeedAuthorisation(entityExpression = "#niveau", id = "#id") @CascadeAuthorised` |
| `GET /api/tableau-bord` (aperçu) | `@LevelRequired(1)`, limité aux diocèses dont le compte est responsable |
| `GET /api/moi` | `@LevelRequired(LevelRequired.TOUT_COMPTE)` |

Détail des routes et de leurs réponses dans les fichiers de chaque domaine.

## Décisions techniques et raisons

- **JWT sans état** : aucune session serveur, ce qui convient à un back-office Angular et à une
  application mobile.
- **Rôle porté par le clergé, pas par le compte** : un compte est toujours lié à une personne du
  clergé ; son rôle ecclésiastique détermine ses droits.
- **Périmètre déduit de `responsable_id`** (sprint 3) : aucune table d'affectation. Changer le
  responsable d'une entité change les droits, et le périmètre est l'union des sous-arbres dont le
  clergé est responsable.
- **Niveau 1 = le plus haut (échelle inversée, V5 du 2026-12-15)** : `role.niveau` sert à
  `@LevelRequired` pour les opérations hors hiérarchie (diocèse, clergé, comptes, imports). L'admin est
  au niveau 1 ; plus le niveau est grand, plus l'accès est restreint. Le niveau est égal à l'id du rôle,
  ce qui suit la numérotation des fichiers d'import, et l'échelle reste ouverte vers le bas (`niveau
  >= 1`, sans borne haute) pour accueillir de nouveaux rôles (ex. « Responsable », 7). Remplace l'échelle
  « 5 = le plus haut » du sprint 3. Le rôle ADMIN est supprimé.
- **Compte sans rôle = aucun accès** : `SANS_NIVEAU = Integer.MAX_VALUE` ne satisfait que
  `TOUT_COMPTE`. Exposé comme `null` dans les réponses, pour ne pas publier une valeur technique.
- **Annotations traitées par un `AuthorizationManager`** plutôt que par un aspect AOP : aucune
  dépendance ajoutée, et un refus produit le `403` standard de Spring Security. Le manager reçoit
  `AutorisationService` par `ObjectProvider`, car il est créé avant les repositories JPA.
- **`404` écrit par un `@RestControllerAdvice`** plutôt que par `ResponseStatusException` :
  `sendError` renverrait vers `/error`, qui perd le contexte de sécurité d'une requête sans état.
- **Lectures publiques maintenues** pour le mobile. Seules les vues du back-office (tableau de bord,
  `/api/moi`) exigent un jeton et suivent le périmètre.
- **Lectures publiques** : l'application mobile grand public consulte les données sans compte
  (cahier des charges).
- **Lecture du jeton sans exception** : `JwtService` renvoie `null` ou `false` au lieu de propager une
  `JwtException`. Un jeton expiré ou falsifié est donc traité comme une absence d'authentification
  (testé par `JwtServiceTest`).
- **Sans authentification, la réponse est `403`** : aucun point d'entrée d'authentification n'est
  configuré. `Sprint2ControllerTest.importDesLimitesRefuseSansAuthentification` attend ce `403`.

## État actuel connu

- Connexion, inscription (publique) et déconnexion côté client sont fonctionnelles.
- RBAC du sprint 3 en place : niveaux 1 (Évêque) à 6 (Diacre) depuis la V5 du 2026-12-15, et périmètre
  par responsable. Vérifié de bout en bout le 2026-12-15 : Évêque `200`, Doyen et Katekista `403` sur
  `GET /api/test/admin-only` et l'aperçu. Il est testé par
  `PerimetreAuthorizationManagerTest`, `Sprint3ControllerTest` et `Sprint3PostgisIntegrationTest`
  ([tests.md](tests.md)), et vérifié de bout en bout le 2026-11-20 sur une base neuve.
- **Comptes de test** : `400-data.sql` crée 7 comptes, un par responsable, couvrant les 5 niveaux
  (`eveque.antananarivo`, `eveque.toamasina`, `archidiacre.analamanga`, `doyen.tana`,
  `doyen.toamasina`, `presbytere.saintjoseph`, `katekista.saintetherese`), avec un mot de passe
  commun (voir le commentaire du fichier). Données détaillées : [generalite.md](generalite.md).
  Vérifiés le 2026-11-22 : connexion, niveau et racines de `/api/moi` corrects pour chacun.
- Aucun refresh token, aucune révocation, aucune protection contre la force brute.

## Écarts connus avec le code / dette identifiée

- **`System.out.println` dans `JwtAuthenticationFilter`** : il affiche l'en-tête `Authorization`
  (donc le jeton) et le nom extrait à chaque requête.
- **CORS déclaré deux fois** : `@CrossOrigin` sur `AuthController` (origines fixes, ports 4200 et
  8084) en plus de la configuration globale de `SecurityConfig`.
- `jwt.secret` écrit en clair dans `application.properties` et recopié dans `JwtServiceTest`
  ([generalite.md](generalite.md)).
- **`POST /api/auth/register` est public** (choix du 2026-11-22) : n'importe qui peut créer un compte
  rattaché à un clergé actif qui n'a pas encore de compte, et hériter de ses droits, niveau 1 (Évêque) compris.
  L'import du clergé (sprint 4) aggrave ce risque : le rôle vient alors du fichier, et non plus de la
  plus haute responsabilité (règle de V3). Le niveau 1 de l'Évêque, et les niveaux 2 à 4 de dizaines
  de membres sans aucune responsabilité, deviennent accessibles par simple inscription. Choix confirmé
  le 2026-12-15 (inscription publique maintenue).
- **`register` répond `500` dans deux cas** : `clergeId` absent (`findById(null)`), et clergé qui a déjà
  un compte (contrainte UNIQUE sur `utilisateur.clerge_id`).
- **Aucun compte sur une base neuve** depuis que `400-data.sql` est entièrement commenté (constaté le
  2026-12-15) : il n'y a ni rôle, ni clergé, ni utilisateur, et l'inscription publique exige un clergé
  existant. Il faut créer un premier compte de niveau 1 (rôle Évêque, son clergé et un utilisateur)
  avant de pouvoir lancer l'import des données.
- **Comptes au mot de passe connu** chargés par `400-data.sql` sur toute base neuve, y compris en
  production.
- **Rollback V3 approximatif** : `V3__sprint3_rbac_rollback.sql` fait les correspondances suivantes.
  L'ancien rôle exact d'un clergé n'est pas conservé :
  - Évêque → Admin ;
  - Archidiacre, Doyen et Presbytère → Curé ;
  - Katekista → Diacre.
- **Le niveau du rôle et le niveau des responsabilités ne sont pas liés** : un clergé de niveau 5 (Katekista)
  responsable d'un diocèse gère tout ce diocèse. `@LevelRequired` ne s'applique qu'aux opérations hors
  hiérarchie.
- **Un compte peut se désigner responsable** : un responsable qui modifie son entité peut choisir
  n'importe quel `responsableId` actif, et donc transmettre ses droits sur cette entité.
- **Une exception non traitée sur une requête anonyme sort en `403`, pas en `500`** : l'erreur est
  redirigée vers `/error`, qui exige une authentification. Exemple : `GET /api/test/protected` sans
  jeton. Pour un appelant authentifié, la même exception sort en `500`.
- `PasswordEncoderTest` ne fait aucune assertion : il affiche un hash avec `System.out.println`.

## Dernière mise à jour

2026-12-15 — Écart : base neuve sans aucun compte (`400-data.sql` commenté), premier compte de niveau 1 à prévoir.

2026-12-15 — Tableau des accès : l'import généralisé (`/api/imports`, niveau 1) remplace l'import du clergé seul.

2026-12-15 — Échelle des niveaux inversée (V5) : 1 = Évêque … 6 = Diacre, `@LevelRequired(n)` = `niveau <= n`, `TOUT_COMPTE`, compte sans rôle sans accès (`niveau` `null` dans les réponses).

2026-12-15 — Rôles renumérotés par V4 (Évêque 1 … Diacre 6), niveau 0 = Diacre ; risque de l'inscription publique précisé pour l'import du clergé.

2026-11-22 — Suppression de l'endpoint temporaire `POST /api/outils/hash` (`OutilController`) après validation des comptes de test.

2026-11-22 — `/api/auth/register` redevenu public ; endpoint temporaire `POST /api/outils/hash` ; comptes de test de `400-data.sql` à la place du premier compte créé en SQL.

2026-11-20 — RBAC du sprint 3 : niveaux 1 à 5, périmètre par `responsable_id`, annotations `@LevelRequired` / `@NeedAuthorisation` / `@CascadeAuthorised`, `GET /api/moi`, `/register` réservé au niveau 5, fin du rôle ADMIN, compte désactivé si le clergé est supprimé.

2026-11-20 — Accès public à Swagger (`permitAll`) et schéma `bearerAuth`. Correction : `/api/test/protected` répond `403` sans jeton (et non 200, comme indiqué à tort).

2026-11-20 — Création du fichier (système documentaire initial).
