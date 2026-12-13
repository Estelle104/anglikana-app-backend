# 08 — Cache HTTP

Base : **RFC 9111** (rend obsolète la RFC 7234, elle-même issue de la RFC 2616 — les deux sont
citées par restfulapi.net), RFC 9110 §13, RFC 5861 (`stale-while-revalidate`).

---

### R-CAC-01 — `Cache-Control` explicite sur toute réponse
**MUST**

Sans directive, le comportement dépend d'heuristiques (RFC 9111 §4.2.2) qui varient selon
l'implémentation. Ne jamais laisser le cache deviner.

| Type de réponse | Directive |
|---|---|
| Donnée publique stable (référentiels, catégories, pays) | `public, max-age=3600` |
| Donnée propre à un utilisateur | `private, max-age=60` |
| Donnée sensible (jetons, paiements, santé) | `no-store` |
| Donnée volatile à revalider systématiquement | `no-cache` (= revalider, ≠ ne pas stocker) |

`no-cache` autorise le stockage mais impose la revalidation. `no-store` interdit le stockage.
Cette confusion est une source récurrente de fuite.

**Vérifiable par :** aucune réponse `2xx` sans `Cache-Control`.

---

### R-CAC-02 — Réponse authentifiée ⇒ jamais dans un cache partagé
**MUST**

RFC 9111 §3.5 : une réponse à une requête portant `Authorization` ne doit pas être stockée par un
cache partagé, sauf directive explicite (`public`, `must-revalidate`, `s-maxage`).
Ne jamais rétablir cette autorisation par inadvertance.

```http
Cache-Control: private, no-store
```

Une seule réponse mal étiquetée derrière un CDN peut servir les données d'un utilisateur à un
autre. C'est la défaillance de cache la plus fréquente et la plus grave.

**Vérifiable par :** aucune réponse contenant des données propres à l'appelant ne porte `public`
ou `s-maxage`.

---

### R-CAC-03 — Validation conditionnelle systématique
**SHOULD**

```http
GET /tickets/42
If-None-Match: "a1b2c3d4"

HTTP/1.1 304 Not Modified
ETag: "a1b2c3d4"
Cache-Control: private, max-age=60
```

`304` économise la bande passante **et** la sérialisation. `ETag` (`R-IDE-04`) est préférable à
`Last-Modified` : précision à la seconde insuffisante, et une ressource peut changer sans que la
date bouge.

Une réponse `304` **NE DOIT PAS** avoir de corps, et doit reporter les en-têtes de validation et
de cache.

**Vérifiable par :** un `GET` avec `If-None-Match` correspondant renvoie `304` sans corps.

---

### R-CAC-04 — `Vary` sur toute réponse négociée
**MUST**

Voir `R-REP-04`. Rappel : `Vary: *` rend la réponse non réutilisable et n'est pas un substitut à
`no-store`.

**Vérifiable par :** toute réponse influencée par `Accept`, `Accept-Language` ou
`Accept-Encoding` porte le `Vary` correspondant.

---

### R-CAC-05 — Durées courtes et honnêtes
**SHOULD**

Un `max-age` trop long ne se rattrape pas : un cache client ou intermédiaire ne se purge pas à la
demande. Quelques secondes à quelques minutes suffisent le plus souvent à absorber les pics.

`stale-while-revalidate=30` (RFC 5861) permet de servir une réponse périmée pendant que la
revalidation s'effectue en arrière-plan — excellent compromis latence/fraîcheur.

> ⚠️ Ne pas reprendre le conseil hérité de la RFC 2616 consistant à poser `Expires` à un an pour
> dire « n'expire jamais ». `Expires` est un mécanisme de repli ; `Cache-Control: max-age` est
> prioritaire et plus lisible.

**Vérifiable par :** aucun `max-age` supérieur à la durée de tolérance métier documentée.

---

### R-CAC-06 — Les écritures invalident le cache
**MUST**

RFC 9111 §4.4 : une réponse non-erreur à `POST`/`PUT`/`PATCH`/`DELETE` invalide l'URI cible.
Cela ne suffit pas pour les **collections** : `POST /tickets` n'invalide pas `/tickets?status=open`.

Deux réponses possibles :
- `max-age` très court sur les collections (quelques secondes) ;
- purge explicite côté CDN/cache applicatif par étiquette (*surrogate key*).

**Vérifiable par :** après une écriture, une lecture de la collection reflète le changement dans
la fenêtre documentée.

---

### R-CAC-07 — Ne pas cacher ce qui n'est pas idempotent
**MUST NOT**

Ne jamais rendre cacheable une réponse `POST` autrement que par exception documentée et bornée.
En pratique : ne pas le faire.

**Vérifiable par :** aucune réponse `POST` ne porte `max-age` ou `s-maxage` positif.

---

### R-CAC-08 — Cache applicatif : la cohérence prime sur le gain
**SHOULD**

Le cache serveur (Redis, Caffeine…) est distinct du cache HTTP et n'est pas régi par ces en-têtes.
Trois règles :
- clé de cache incluant **tous** les discriminants, **identité de l'appelant comprise** si la
  donnée est filtrée par droits ;
- TTL court par défaut, invalidation explicite à l'écriture ;
- en cas de doute sur la cohérence, ne pas cacher.

Un cache applicatif qui ignore les droits d'accès dans sa clé produit exactement la même fuite
que `R-CAC-02`.

**Vérifiable par :** toute clé de cache d'une donnée filtrée par droits contient l'identité ou le
périmètre d'autorisation.
