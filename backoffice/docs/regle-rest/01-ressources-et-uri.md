# 01 — Ressources et URI

Base : RFC 3986 (syntaxe des URI), RFC 9110 §7.1, restfulapi.net/resource-naming.

---

### R-URI-01 — Une URI identifie une ressource, jamais une action
**MUST**

Le chemin ne contient que des **noms**. L'action est portée par la méthode HTTP.
Un verbe dans le chemin signifie qu'on fait du RPC sur HTTP, pas du REST.

```
✅ GET    /tickets/42
✅ DELETE /tickets/42
❌ GET    /getTicket?id=42
❌ POST   /tickets/42/delete
```

**Vérifiable par :** aucun segment de chemin n'est un verbe conjugué ou un nom d'opération CRUD
(`get`, `create`, `update`, `delete`, `fetch`, `list`, `save`, `do*`).

---

### R-URI-02 — Collection au pluriel, élément par son identifiant
**MUST**

```
/tickets              → collection
/tickets/{ticketId}   → élément
/tickets/{id}/comments        → sous-collection
/tickets/{id}/comments/{cid}  → élément de sous-collection
```

Ne pas mélanger singulier et pluriel dans la même API (`/ticket/42` et `/users` = incohérent).

**Vérifiable par :** tout segment non paramétré désignant une collection est au pluriel ; tout
segment `{id}` est directement précédé de sa collection.

---

### R-URI-03 — Limiter l'imbrication à deux niveaux
**SHOULD**

L'imbrication n'est justifiée que si la sous-ressource **n'a pas d'existence propre** hors de son
parent. Au-delà de deux niveaux, exposer la ressource à la racine et filtrer par paramètre.

```
✅ GET /tickets/42/comments
✅ GET /comments?ticketId=42&authorId=7
❌ GET /organisations/1/sites/3/tickets/42/comments/9/reactions
```

**Vérifiable par :** le chemin compte au plus 2 paires `collection/{id}` avant la ressource cible.

---

### R-URI-04 — Minuscules et tirets (`kebab-case`)
**MUST**

Le composant *path* d'une URI est sensible à la casse (RFC 3986 §6.2.2.1) — seuls le schéma et
l'hôte ne le sont pas. Une API qui répond indifféremment à `/managedDevices` et `/manageddevices`
crée deux identifiants pour une même ressource.

```
✅ /device-management/managed-devices
❌ /deviceManagement/managedDevices
❌ /device_management/managed_devices
❌ /Device-Management/Managed-Devices
```

Le `snake_case` n'est pas un défaut technique, mais la cohérence prime : **choisir une convention
et la tenir**. Le `kebab-case` est la plus répandue côté chemin.

**Vérifiable par :** `^/[a-z0-9-/{}]+$` sur le chemin (hors paramètres).

---

### R-URI-05 — Pas de slash final
**SHOULD**

`/tickets` et `/tickets/` sont deux URI distinctes. Choisir la forme sans slash final et
rediriger l'autre en `301` plutôt que de servir les deux.

**Vérifiable par :** aucune route déclarée ne se termine par `/`.

---

### R-URI-06 — Pas d'extension de fichier dans l'URI
**MUST**

Le format est négocié par les en-têtes `Accept` / `Content-Type`, pas par le chemin.

```
✅ GET /tickets/42        + Accept: application/json
❌ GET /tickets/42.json
❌ GET /tickets/42.xml
```

**Vérifiable par :** aucun segment de chemin ne se termine par `.json`, `.xml`, `.csv`, etc.

**Exception (MAY) :** un export de fichier destiné à être téléchargé par un navigateur peut
exposer une ressource dédiée (`/reports/{id}/export?format=csv`) avec `Content-Disposition`.

---

### R-URI-07 — La query string filtre, elle n'identifie pas
**MUST**

Le chemin identifie ; la query string trie, filtre, pagine, projette.

```
✅ GET /tickets/42
✅ GET /tickets?status=open&assignee=7&sort=-createdAt&page=2
❌ GET /tickets?id=42         (identification via query string)
```

**Vérifiable par :** aucun paramètre de requête ne constitue à lui seul la clé primaire de la
ressource retournée.

---

### R-URI-08 — Aucune donnée sensible dans l'URI
**MUST NOT**

Les URI sont journalisées par les serveurs, proxys, CDN et navigateurs, et fuitent via `Referer`.
Jamais de jeton, clé d'API, mot de passe, identifiant de session ou donnée personnelle dans
le chemin ou la query string.

```
❌ GET /users/42/profile?apiKey=sk_live_abcd1234
❌ GET /reset-password?token=eyJhbGciOi...
✅ GET /users/42/profile     + Authorization: Bearer <token>
```

**Vérifiable par :** aucun nom de paramètre parmi `token|key|apikey|password|secret|session|ssn`.

---

### R-URI-09 — Identifiants opaques dans les URI publiques
**SHOULD**

Un entier auto-incrémenté rend les ressources énumérables et facilite l'exploitation d'une faille
d'autorisation au niveau objet (OWASP API1:2023 — BOLA). Préférer UUID/ULID, ou un identifiant
public distinct de la clé technique.

> ⚠️ Un identifiant non devinable est une **mesure de défense en profondeur, pas un contrôle
> d'accès**. `R-SEC-02` reste obligatoire dans tous les cas.

**Vérifiable par :** les identifiants exposés ne sont pas des entiers séquentiels.

---

### R-URI-10 — Actions non-CRUD : réifier ou nommer explicitement
**SHOULD**

Certaines opérations ne se modélisent pas en CRUD (`publier`, `annuler`, `relancer`). Deux
approches acceptables, à choisir **une seule fois pour toute l'API** :

1. **Réification** — l'action devient une ressource que l'on crée :
   ```
   POST /tickets/42/escalations      → 201 + /tickets/42/escalations/7
   POST /exports                     → 202 + /exports/9
   ```
2. **Sous-ressource d'action nommée** (pragmatique, assumée comme non purement REST) :
   ```
   POST /tickets/42/close
   ```

La réification est préférable : elle produit un historique interrogeable, donne une cible au
polling (`R-ASY-*`) et reste idempotable via `Idempotency-Key` (`R-IDE-02`).

**Vérifiable par :** les actions sont exposées en `POST` sur une sous-ressource, jamais en `GET`.

---

### R-URI-11 — Les URI publiées sont un contrat
**MUST**

Une URI diffusée ne change pas. Si elle doit changer, l'ancienne répond `301` (ressource déplacée)
ou `410` (supprimée définitivement) — jamais `404` silencieux.

**Vérifiable par :** toute route supprimée ou renommée possède une entrée de redirection ou de
gone, et un en-tête `Deprecation`/`Sunset` (`R-VER-05`).
