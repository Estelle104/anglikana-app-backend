# 02 — Méthodes HTTP

Base : **RFC 9110 §9** (sémantique des méthodes). Les tableaux de restfulapi.net fondés sur la
RFC 2616 sont réalignés ici.

## Tableau de référence

| Méthode | Sûre | Idempotente | Cacheable | Corps de requête |
|---|---|---|---|---|
| `GET` | ✅ | ✅ | ✅ | Sans sémantique définie — **ne pas utiliser** |
| `HEAD` | ✅ | ✅ | ✅ | Non |
| `OPTIONS` | ✅ | ✅ | ❌ | Non |
| `POST` | ❌ | ❌ | Seulement si `Cache-Control`/`Expires` explicite | Oui |
| `PUT` | ❌ | ✅ | ❌ | Oui |
| `PATCH` | ❌ | ❌ par défaut (peut l'être — voir `R-MET-06`) | ❌ | Oui |
| `DELETE` | ❌ | ✅ | ❌ | Sans sémantique définie |

- **Sûre** = aucun effet de bord attendu sur l'état du serveur.
- **Idempotente** = *l'effet sur le serveur* de N requêtes identiques est celui d'une seule.
  Ce n'est **pas** une promesse que la réponse soit identique à chaque fois.

---

### R-MET-01 — `GET` ne modifie jamais d'état
**MUST NOT**

Aucune écriture métier déclenchée par un `GET`. Les crawlers, préchargements navigateur et
caches rejouent les `GET` librement.

Tolérés : compteurs de consultation, journaux, mise en cache — effets non visibles du client et
non destructifs.

**Vérifiable par :** aucun handler `GET` n'appelle une opération d'écriture métier ou une
transaction modifiante.

---

### R-MET-02 — Pas de corps dans une requête `GET`
**SHOULD NOT**

RFC 9110 §9.3.1 : le contenu d'un `GET` n'a **pas de sémantique définie** ; proxys et clients
peuvent le supprimer. Pour une recherche trop complexe pour la query string, exposer une
ressource de recherche dédiée :

```
POST /tickets/search        { "filter": { ... } }   → 200
```
Cette réponse n'est pas cacheable par HTTP — le compromis est assumé et documenté.

**Vérifiable par :** aucune route `GET` ne déclare de schéma de corps de requête.

---

### R-MET-03 — `POST` crée : `201` + `Location`
**MUST**

```http
POST /tickets
Content-Type: application/json

HTTP/1.1 201 Created
Location: /tickets/42
Content-Type: application/json
{ "id": 42, ... }
```

- Création achevée → `201` + `Location` pointant vers la ressource créée.
- Traitement différé → `202` (voir `11-async-et-taches-longues.md`).
- `POST` non créateur (calcul, recherche) → `200` avec le résultat.

**Vérifiable par :** toute réponse `201` porte un en-tête `Location`.

---

### R-MET-04 — `PUT` remplace intégralement la ressource
**MUST**

Le corps d'un `PUT` est la représentation **complète** cible. Tout champ modifiable absent est
remis à sa valeur par défaut ou vidé — il n'est pas « conservé ». Si le besoin est une mise à
jour partielle, c'est `PATCH`.

- Modification d'une ressource existante → `200` (avec représentation) ou `204`.
- Création à une URI choisie par le client (rare, ressources de type *store*) → `201` + `Location`.

**Vérifiable par :** le schéma de corps d'un `PUT` marque tous les champs modifiables comme requis.

---

### R-MET-05 — `PATCH` : déclarer et valider le format de patch
**MUST**

`PATCH` transporte un **delta**, pas une ressource. Le format doit être explicite :

| Type de média | Spécification | Usage |
|---|---|---|
| `application/merge-patch+json` | RFC 7396 | Défaut recommandé. Simple, `null` supprime un champ. |
| `application/json-patch+json` | RFC 6902 | Opérations `add/remove/replace/move/copy/test`. Pour les tableaux et les patchs conditionnels. |

Un `Content-Type` non supporté → **`415 Unsupported Media Type`**.

```http
PATCH /tickets/42
Content-Type: application/merge-patch+json

{ "status": "closed", "assignee": null }
```

> ⛔ Ne pas accepter `application/json` sur un `PATCH` en supposant une sémantique de fusion
> implicite : le client ne peut alors pas distinguer « effacer » de « ne pas toucher ».

**Vérifiable par :** chaque route `PATCH` déclare un type de média de patch et renvoie `415` sur
tout autre type.

---

### R-MET-06 — Rendre `PATCH` idempotent quand c'est possible
**SHOULD**

RFC 5789 : `PATCH` n'est **pas nécessairement** idempotent — pas « jamais ». Un merge-patch
d'affectation (`{"status":"closed"}`) l'est ; un patch relatif (`{"op":"increment"}`) ne l'est pas.

- Éviter les opérations relatives dans les patchs.
- Sinon, protéger par `If-Match` (`R-IDE-05`) ou `Idempotency-Key` (`R-IDE-02`).

**Vérifiable par :** aucun opérateur relatif/incrémental dans les schémas de patch.

---

### R-MET-07 — `DELETE` est idempotent
**MUST**

Le **second** `DELETE` ne doit produire aucun effet supplémentaire. Le code renvoyé est un choix
de conception, à tenir de façon uniforme :

| Choix | 1er appel | Appels suivants |
|---|---|---|
| A (recommandé) | `204` | `404` |
| B | `204` | `204` |

Le choix A distingue « supprimé maintenant » de « inexistant » ; le choix B simplifie les clients
qui rejouent. **Documenter lequel s'applique.**

⛔ Un `DELETE` dont la cible dépend de l'état (`DELETE /queue/last`) n'est **pas** idempotent :
le modéliser autrement (`DELETE /queue/items/{id}` après lecture, ou `POST /queue/pop`).

**Vérifiable par :** un test d'intégration appelle `DELETE` deux fois et vérifie l'absence
d'effet de bord supplémentaire.

---

### R-MET-08 — `405` s'accompagne toujours de `Allow`
**MUST**

RFC 9110 §15.5.6 : une réponse `405` **DOIT** contenir `Allow`.

```http
HTTP/1.1 405 Method Not Allowed
Allow: GET, POST
```

Cas courant : `PUT`/`PATCH`/`DELETE` sur une collection → `405`, sauf si l'opération de masse est
volontairement exposée (`R-MET-10`).

**Vérifiable par :** toute réponse `405` porte `Allow`.

---

### R-MET-09 — Supporter `HEAD` et `OPTIONS`
**SHOULD**

`HEAD` = `GET` sans corps (mêmes en-têtes, `Content-Length` inclus) ; utile pour tester
l'existence et la fraîcheur sans transférer la charge utile. `OPTIONS` répond `Allow` et sert au
*preflight* CORS. La plupart des frameworks les fournissent : ne pas les désactiver.

**Vérifiable par :** `HEAD /ressource` renvoie le même statut et les mêmes en-têtes que `GET`,
sans corps.

---

### R-MET-10 — Opérations de masse : ressource dédiée, jamais méthode détournée
**SHOULD**

```
❌ DELETE /tickets                      (supprime toute la collection)
❌ POST   /tickets  + X-HTTP-Method-Override: DELETE
✅ POST   /tickets/bulk-delete   { "ids": [1,2,3] }   → 200 + rapport par élément
```

La réponse indique le résultat **par élément**, car un lot peut réussir partiellement :

```json
{ "results": [
    { "id": 1, "status": 204 },
    { "id": 2, "status": 404 },
    { "id": 3, "status": 403 } ] }
```

Le statut global est `200` (le lot a été traité), pas le statut de l'élément le plus défavorable.

**Vérifiable par :** aucune route n'accepte `X-HTTP-Method-Override` ni `_method` ; les routes de
lot renvoient un rapport par élément.

---

### R-MET-11 — `Content-Type` requis dès qu'il y a un corps
**MUST**

Requête avec corps sans `Content-Type`, ou avec un type non supporté → `415`. Le serveur ne
devine jamais le format.

**Vérifiable par :** un test envoie un corps sans `Content-Type` et attend `415`.
