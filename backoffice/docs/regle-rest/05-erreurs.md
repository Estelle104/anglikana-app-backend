# 05 — Format d'erreur

Base : **RFC 9457 — Problem Details for HTTP APIs** (juillet 2023, rend obsolète la RFC 7807).
restfulapi.net ne traite pas ce sujet : c'est la lacune la plus coûteuse du site, chaque API y
réinventant son propre format d'erreur.

---

### R-ERR-01 — Toute erreur renvoie `application/problem+json`
**MUST**

```http
HTTP/1.1 422 Unprocessable Content
Content-Type: application/problem+json

{
  "type": "https://api.example.com/problems/validation-error",
  "title": "La requête contient des champs invalides",
  "status": 422,
  "detail": "Le champ 'dueDate' doit être postérieur à 'createdAt'.",
  "instance": "/tickets/42",
  "traceId": "0af7651916cd43dd8448eb211c80319c"
}
```

| Membre | Obligation | Rôle |
|---|---|---|
| `type` | **MUST** | URI **stable** identifiant le type de problème. C'est la clé machine. |
| `title` | **MUST** | Résumé humain, court, **constant pour un `type` donné**. |
| `status` | **SHOULD** | Doit être identique au code HTTP de la réponse. |
| `detail` | **SHOULD** | Explication propre à **cette occurrence**. |
| `instance` | **MAY** | URI de l'occurrence. |
| extensions | **MAY** | Tout membre supplémentaire (`errors`, `traceId`, `retryAfter`…). |

**Vérifiable par :** toutes les réponses `4xx`/`5xx` déclarent `application/problem+json`.

---

### R-ERR-02 — `type` est une URI documentée et stable
**MUST**

- `type` absent vaut `"about:blank"` (RFC 9457 §3.1.1) — alors `title` doit reprendre le libellé
  du code HTTP. À n'utiliser que pour les erreurs sans sémantique propre.
- L'URI **devrait** être déréférençable et pointer vers la documentation du problème.
- Elle ne change jamais : c'est sur elle que les clients branchent leur logique.

Maintenir un registre projet : `/problems/validation-error`, `/problems/insufficient-quota`,
`/problems/ticket-already-closed`…

**Vérifiable par :** chaque `type` émis figure dans le registre documenté du projet.

---

### R-ERR-03 — Ne jamais brancher un client sur `title` ou `detail`
**MUST NOT**

`title` et `detail` sont destinés aux humains et peuvent être reformulés ou traduits.
La logique cliente s'appuie sur `status` + `type` (+ éventuellement un code d'extension).

**Vérifiable par :** aucun test ni code client ne compare une chaîne de `title`/`detail`.

---

### R-ERR-04 — Erreurs de validation : extension `errors`
**SHOULD**

RFC 9457 autorise les membres d'extension. Convention recommandée :

```json
{
  "type": "https://api.example.com/problems/validation-error",
  "title": "Champs invalides",
  "status": 422,
  "errors": [
    { "pointer": "/dueDate", "code": "date.before", "detail": "Doit être postérieure à createdAt" },
    { "pointer": "/assignee/id", "code": "required", "detail": "Champ obligatoire" }
  ]
}
```

- `pointer` : JSON Pointer (RFC 6901) vers le champ fautif ; `parameter` pour un paramètre de
  requête.
- `code` : identifiant machine stable, traduisible côté client.
- **Remonter toutes les erreurs en une fois**, pas la première seulement.

**Vérifiable par :** une requête avec deux champs invalides renvoie deux entrées dans `errors`.

---

### R-ERR-05 — `detail` ne contient aucune donnée sensible ni interne
**MUST NOT**

Interdits : traces de pile, requêtes SQL, chemins de fichiers, noms d'hôtes internes, versions de
dépendances, valeurs de champs sensibles renvoyées en écho (mot de passe, jeton, numéro complet
de carte).

**Vérifiable par :** les réponses d'erreur de production sont vérifiées contre une liste de motifs
interdits (`at com.`, `SELECT `, `/var/`, `Exception`).

---

### R-ERR-06 — Identifiant de corrélation dans chaque erreur
**SHOULD**

Ajouter `traceId` (format W3C Trace Context) en extension, et le journaliser côté serveur avec
le détail technique complet. Le support peut alors relier le ticket utilisateur au log sans
exposer quoi que ce soit.

**Vérifiable par :** toute réponse `5xx` contient un identifiant de corrélation retrouvable dans
les logs.

---

### R-ERR-07 — Un seul format d'erreur pour toute la surface
**MUST**

Y compris pour les erreurs produites **hors du code applicatif** : passerelle, reverse proxy,
framework (404 de routage, 405, 415, 413, 429, 401 du filtre d'authentification).
C'est le cas le plus souvent manqué : une API renvoie du `problem+json` pour ses erreurs métier
et du HTML ou du JSON maison pour les erreurs d'infrastructure.

**Vérifiable par :** un test de bout en bout couvre `404` de routage, `405`, `415`, `413`, `429`
et `401`, et vérifie le `Content-Type` `application/problem+json`.

---

### R-ERR-08 — Les messages destinés à l'utilisateur final ne viennent pas du serveur
**SHOULD**

Le serveur émet un `type` + un `code` stables. La traduction et la formulation relèvent du client,
qui connaît la langue et le contexte d'affichage. Si le serveur doit localiser, il s'appuie sur
`Accept-Language` et ajoute `Vary: Accept-Language`.

**Vérifiable par :** les libellés d'interface sont résolus depuis les catalogues du client, pas
depuis `detail`.
