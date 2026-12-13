# 03 — Codes de statut HTTP

Base : **RFC 9110 §15**, RFC 6585, RFC 7538, RFC 8470, registre IANA des codes de statut.
La liste exhaustive de restfulapi.net contient des codes propriétaires et des libellés périmés :
voir `99-recommandations-ecartees.md`.

## Liste blanche

Une API métier n'a pratiquement jamais besoin d'autre chose que ceci.

| Code | Nom (RFC 9110) | Quand |
|---|---|---|
| `200` | OK | Succès avec corps |
| `201` | Created | Ressource créée — `Location` obligatoire |
| `202` | Accepted | Traitement asynchrone accepté — ressource de suivi obligatoire |
| `204` | No Content | Succès sans corps (`DELETE`, `PUT`/`PATCH` sans retour) |
| `206` | Partial Content | Réponse à un `Range` |
| `301` / `308` | Moved Permanently / Permanent Redirect | URI définitivement déplacée (`308` conserve la méthode) |
| `303` | See Other | Rediriger vers le résultat d'un traitement (`POST` → `GET`) |
| `304` | Not Modified | Validation conditionnelle réussie |
| `307` | Temporary Redirect | Redirection temporaire conservant la méthode |
| `400` | Bad Request | Requête malformée ou paramètre invalide |
| `401` | Unauthorized | Authentification absente ou invalide — `WWW-Authenticate` obligatoire |
| `403` | Forbidden | Authentifié mais non autorisé |
| `404` | Not Found | Ressource inexistante (ou masquée délibérément) |
| `405` | Method Not Allowed | `Allow` obligatoire |
| `406` | Not Acceptable | Aucun format de `Accept` ne peut être produit |
| `409` | Conflict | Conflit avec l'état courant (doublon, transition interdite) |
| `410` | Gone | Ressource supprimée définitivement |
| `412` | Precondition Failed | `If-Match`/`If-None-Match` non satisfaite |
| `413` | Content Too Large | Charge utile trop volumineuse |
| `415` | Unsupported Media Type | `Content-Type` de la requête non supporté |
| `422` | Unprocessable Content | Syntaxe valide, sémantique métier invalide |
| `428` | Precondition Required | Requête conditionnelle exigée (RFC 6585) |
| `429` | Too Many Requests | Quota dépassé — `Retry-After` obligatoire (RFC 6585) |
| `500` | Internal Server Error | Erreur non prévue |
| `502` / `503` / `504` | Bad Gateway / Service Unavailable / Gateway Timeout | Indisponibilité amont ou surcharge |

---

### R-STA-01 — N'émettre que des codes enregistrés à l'IANA
**MUST NOT**

Jamais de code propriétaire : `420` (Twitter), `444`/`499` (Nginx), `449`/`450` (Microsoft),
`418`. Les clients, proxys et bibliothèques HTTP ne savent pas les interpréter.

**Vérifiable par :** tout code émis appartient au registre IANA, et de préférence à la liste
blanche ci-dessus.

---

### R-STA-02 — Le code porte le résultat, jamais le corps seul
**MUST**

```
❌ HTTP/1.1 200 OK        { "success": false, "error": "not found" }
✅ HTTP/1.1 404 Not Found { "type": "...", "title": "Ticket introuvable", ... }
```

Un `200` sur une erreur casse toute la chaîne HTTP : retry, cache, supervision, circuit breakers.

**Vérifiable par :** aucune réponse `2xx` ne contient un indicateur d'échec dans le corps.

---

### R-STA-03 — `204` signifie corps vide, `200` signifie corps présent
**MUST**

`204` **NE DOIT PAS** avoir de corps (RFC 9110 §15.3.5). Ne pas renvoyer `200` avec un corps vide
ni `204` avec un corps.

**Vérifiable par :** `Content-Length: 0` et absence de corps sur toute réponse `204`.

---

### R-STA-04 — `400` vs `422`
**SHOULD**

| Situation | Code |
|---|---|
| JSON illisible, paramètre de type incorrect, en-tête manquant | `400` |
| Champ requis absent, format de champ invalide, règle métier violée | `422` |

`422` est standard depuis RFC 9110 §15.5.21 (renommé *Unprocessable Content*) — ce n'est plus un
code WebDAV. Dans les deux cas, le détail va dans le corps `problem+json` (`05-erreurs.md`).

Si l'écosystème du projet n'utilise que `400`, c'est acceptable **à condition d'être uniforme**.

**Vérifiable par :** les erreurs de validation métier utilisent systématiquement le même code.

---

### R-STA-05 — `401` porte `WWW-Authenticate`, `403` ne se négocie pas
**MUST**

- `401` = « je ne sais pas qui tu es, ou tes identifiants sont invalides ». `WWW-Authenticate`
  est **obligatoire** (RFC 9110 §15.5.2) : `WWW-Authenticate: Bearer realm="api", error="invalid_token"`.
- `403` = « je sais qui tu es, tu n'as pas le droit ». Se réauthentifier ne changera rien.

Un jeton expiré → `401` (le client doit rafraîchir), pas `403`.

**Vérifiable par :** toute réponse `401` porte `WWW-Authenticate` ; aucune réponse `403` n'invite
à se réauthentifier.

---

### R-STA-06 — `404` plutôt que `403` sur une ressource d'autrui
**SHOULD**

Répondre `403` sur une ressource existante mais interdite confirme son existence et facilite
l'énumération. Sauf besoin explicite de transparence, renvoyer `404`.

Corollaire : `404` doit être renvoyé **après** le contrôle d'autorisation, avec le même temps de
réponse que le cas inexistant.

**Vérifiable par :** un test avec un compte non autorisé sur une ressource existante attend `404`.

---

### R-STA-07 — `409`, `412`, `428` ont des rôles distincts
**MUST**

| Code | Signification |
|---|---|
| `409 Conflict` | Conflit avec l'état courant : doublon d'unicité, transition d'état interdite, suppression d'une ressource référencée |
| `412 Precondition Failed` | Le client a fourni `If-Match` et l'ETag ne correspond plus (écrasement concurrent évité) |
| `428 Precondition Required` | Le client n'a **pas** fourni de précondition alors que le serveur l'exige |

**Vérifiable par :** les conflits d'accès concurrent renvoient `412`/`428`, pas `409` générique.

---

### R-STA-08 — `429` porte toujours `Retry-After`
**MUST**

```http
HTTP/1.1 429 Too Many Requests
Retry-After: 30
Content-Type: application/problem+json
```

Sans `Retry-After`, le client ne peut que réessayer à l'aveugle et aggraver la surcharge.
Même règle pour `503`.

**Vérifiable par :** toute réponse `429` ou `503` porte `Retry-After`.

---

### R-STA-09 — Une `5xx` ne fuit jamais de détail interne
**MUST NOT**

Pas de trace de pile, de requête SQL, de chemin de fichier, de nom de classe ni de version de
framework dans le corps. Un identifiant de corrélation suffit (`R-ERR-06`).

**Vérifiable par :** les réponses `5xx` de production ne contiennent que `type`, `title`,
`status`, `detail` générique et `traceId`.

---

### R-STA-10 — Ne pas rejouer aveuglément après `5xx` ou timeout
**MUST**

Une `500` ou un timeout **ne garantit pas** que l'opération n'a pas eu lieu. Rejouer un `POST`
non idempotent peut dupliquer. Deux règles :
- Rejeu automatique autorisé uniquement pour les méthodes idempotentes ou les requêtes portant
  un `Idempotency-Key` (`R-IDE-02`).
- Backoff exponentiel avec jitter, plafond de tentatives.

**Vérifiable par :** la politique de retry du client vérifie l'idempotence de la méthode avant
de rejouer.

---

## Correspondance méthode → statut

| | Collection `/tickets` | Élément `/tickets/{id}` |
|---|---|---|
| `GET` | `200` | `200`, `404` |
| `POST` | `201` + `Location`, `202`, `400`, `409`, `422` | `405` (sauf sous-ressource d'action) |
| `PUT` | `405` | `200`/`204`, `201` si création, `404`, `409`, `412`, `428` |
| `PATCH` | `405` | `200`/`204`, `404`, `409`, `412`, `415`, `422` |
| `DELETE` | `405` (sauf lot explicite) | `204`, `404`, `409`, `412` |

Codes transverses applicables partout : `400`, `401`, `403`, `429`, `500`, `503`.
