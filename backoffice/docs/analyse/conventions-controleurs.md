# Conventions de code — contrôleurs et documentation Swagger

> Conventions des contrôleurs REST (`backoffice/src/main/java/com/anglikana/backoffice/controller/`),
> sorties le 2026-12-15 de [conventions-code.md](conventions-code.md) (ancien §7), dont elles suivent
> les principes : conventions **observées** dans le code, sauf la documentation Swagger, **imposée** par
> `CLAUDE.md` §3.1. Les écarts de style sont listés dans [conventions-code.md §15](conventions-code.md).

---

## 1. Routes

- `@RequestMapping("/api/<entite-au-pluriel>")` en minuscules, mots séparés par `-` : `/api/paroisses`, `/api/tableau-bord`, `/api/types-ressource`.
- Sous-ressources hiérarchiques : `/api/paroisses/{id}/eglises`, `/api/dioceses/{id}/regions`.
- Paramètres « niveau » passés en texte (`diocese`, `region`…) et convertis par `NiveauHierarchique.depuisCode`.

---

## 2. Squelette CRUD

| Opération | Signature | Réponses |
|---|---|---|
| Liste | `List<XxxDTO> getAll()` | 200 |
| Détail | `ResponseEntity<XxxDTO> getById(@PathVariable Integer id)` | 200 / 404 |
| Création | `ResponseEntity<?> create(@RequestBody XxxDTO dto)` | 201 / 400 |
| Modification | `ResponseEntity<?> update(@PathVariable Integer id, @RequestBody XxxDTO dto)` | 200 / 400 / 404 |
| Suppression | `ResponseEntity<?> delete(@PathVariable Integer id)` | 204 / 404 |

- Variables : `xxxOptionnel` pour un `Optional`, `saved` / `updated` pour le résultat de `save`.
- Codes HTTP écrits en numérique : `ResponseEntity.status(201)`, `status(401)`, `status(409)`.
- Lorsque le service renvoie un `Optional`, enchaînement fonctionnel :
  ```java
  return service.getZone(niveau, id)
          .<ResponseEntity<?>>map(ResponseEntity::ok)
          .orElse(ResponseEntity.notFound().build());
  ```
- Les validations récurrentes sont factorisées en méthodes privées en bas de classe (`niveauGeographique`, `niveauGeographiqueInvalide`).
- Limites métier en constantes `private static final int` en MAJUSCULES (`LIMITE_RECHERCHE_MAX`).
- Collections paginées : voir [conventions-code.md §5](conventions-code.md).

---

## 3. Sécurité (depuis le sprint 3)

- Plus de `@PreAuthorize` ni de rôle ADMIN. Chaque méthode protégée porte les annotations de `security/`
  (règles complètes dans [securite-authentification.md](securite-authentification.md)) :
  - créer un enfant : `@NeedAuthorisation(entity = EntiteProtegee.<PARENT>, id = "#dto.<parent>Id")` + `@CascadeAuthorised` ;
  - modifier ou supprimer : `@NeedAuthorisation(entity = EntiteProtegee.<ENTITE>, id = "#id")` + `@CascadeAuthorised` ;
  - opération hors hiérarchie : `@LevelRequired(1)` (niveau 1 = Évêque, le plus haut, depuis la
    migration V5 ; plus le niveau est grand, plus l'accès est restreint) ;
  - tout compte connecté, même sans rôle : `@LevelRequired(LevelRequired.TOUT_COMPTE)` (`/api/moi`) ;
  - changement de parent dans un `update` : `autorisationService.verifier(EntiteProtegee.<PARENT>, dto.get<Parent>Id(), true)`
    si l'identifiant diffère du parent actuel.
- `DELETE` d'une entité de la hiérarchie : `404` si absente, puis `409` texte si
  `hierarchieService.refusSuppression(...)` renvoie un motif, sinon `deleteById` (logique) et `204`.
- Lectures `GET /api/**` publiques (règle globale dans [SecurityConfig.java](../../backoffice/src/main/java/com/anglikana/backoffice/config/SecurityConfig.java)),
  sauf `/api/tableau-bord/**` et `/api/moi`, déclarées `authenticated` avant cette règle. Une lecture
  protégée par `@LevelRequired` (comme `/api/imports`) reste refusée (`403`) sans jeton.
- JWT sans état ; le claim `role` porte le nom du rôle (`Doyen`…). Le principal est un
  `UtilisateurConnecte`, injecté par `@AuthenticationPrincipal` (avec `@Parameter(hidden = true)`).

---

## 4. Documentation Swagger (depuis le 2026-11-20)

> Convention **imposée** par `CLAUDE.md` §3.1 pour tout endpoint créé ou modifié, et pas seulement observée.

Chaque contrôleur et chaque endpoint sont annotés avec `io.swagger.v3.oas.annotations.*`, textes en français :
- `@Tag(name, description)` sur la classe, avec un nom de domaine au pluriel et accentué (« Diocèses », « Églises », « Tableau de bord »).
- `@Operation(summary, description)` sur chaque méthode. Le `summary` commence par un verbe à l'infinitif (« Lister les… », « Consulter un… »). La `description` précise l'accès et les règles non évidentes. Formules employées :
  - « Lecture publique, éléments supprimés (etat = -1) exclus. » ;
  - « Réservé au niveau 1 (Évêque). » ;
  - « Réservé au responsable de/du <entité> ou de l'un de ses ancêtres. » ;
  - à la création : « Réservé au responsable de/du <parent> <parent>Id ou de l'un de ses ancêtres. »
- `403` décrit la cause réelle : « Jeton absent ou niveau 1 requis », « Jeton absent ou hors du
  périmètre de … » (ajouter « <parent>Id absent » à la création). `404` couvre aussi le parent
  introuvable produit par `@NeedAuthorisation`, et `409` le refus de suppression (texte).
- `@ApiResponse` : un par code **réellement renvoyé par le code Java**, jamais un code théorique.
  - Avec un retour `ResponseEntity<?>`, le succès précise son schéma : `content = @Content(schema = @Schema(implementation = XxxDTO.class))`, ou `array = @ArraySchema(...)` pour une liste.
  - Les erreurs en texte brut (`400`, `401`, `409`, `413`) utilisent `@Content(mediaType = "text/plain", schema = @Schema(implementation = String.class))`.
  - Les réponses sans corps (`204`, `403`, `404`) utilisent `content = @Content`.
  - Un en-tête porteur de sens est déclaré par `headers = @Header(name, description)` : `Location` d'un
    `202`, `Retry-After` d'un job non terminé (`ImportController`).
- `@SecurityRequirement(name = OpenApiConfig.BEARER_SECURITY_SCHEME)` sur chaque méthode portant `@LevelRequired` ou `@NeedAuthorisation`, et sur toute route qui exige un jeton en pratique.
- `@Parameter(description = ...)` sur les `@PathVariable` et `@RequestParam`. Les descriptions répétées dans une classe sont des constantes `private static final String DESCRIPTION_…` (`GeographieController`, `TableauBordController`, `ImportController`).
- Aucune annotation `@Schema` sur les DTO : les schémas sont déduits des getters.
