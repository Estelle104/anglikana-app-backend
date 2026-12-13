# 06 — Collections : pagination, tri, filtrage

Base : RFC 9110, RFC 8288 (`Link`), restfulapi.net/api-pagination-sorting-filtering,
Microsoft REST API Guidelines, Google AIP-158.

> ⚠️ La page source fonde ses règles sur la **RFC 8040**, qui est la spécification **RESTCONF**
> (configuration d'équipements réseau via HTTP). Ses prescriptions ne font pas autorité pour une
> API métier quelconque. Voir `99-recommandations-ecartees.md`.

---

### R-COL-01 — Toute collection est paginée dès le premier jour
**MUST**

Ajouter la pagination après coup est un changement cassant : les clients existants reçoivent
soudain un sous-ensemble sans le savoir. Une collection non paginée est aussi un vecteur de déni
de service (OWASP API4:2023).

**Vérifiable par :** aucun endpoint de liste ne peut renvoyer un nombre non borné d'éléments.

---

### R-COL-02 — Le serveur impose un plafond dur à la taille de page
**MUST**

Trois valeurs à définir et documenter : **défaut**, **maximum**, comportement au-delà.

```
GET /tickets                 → 20 éléments (défaut)
GET /tickets?size=50         → 50 éléments
GET /tickets?size=5000       → 100 éléments (max), OU 400 Bad Request
```

Choisir l'un des deux comportements (troncature silencieuse au max, ou `400`) et le tenir.
La troncature est plus robuste ; le `400` est plus explicite.

> ⛔ Cette règle **contredit directement** restfulapi.net, qui écrit que l'API ne devrait pas
> imposer de limite dure et devrait servir la taille demandée par le client. C'est une porte
> ouverte à l'épuisement de ressources : un seul `?size=1000000` suffit.

**Vérifiable par :** un test avec `size=999999` vérifie que la réponse est bornée.

---

### R-COL-03 — Ordre de tri total et déterministe
**MUST**

Sans ordre total, la pagination duplique ou omet des éléments entre deux pages. Tout tri doit se
terminer par un critère unique (clé primaire) :

```sql
ORDER BY created_at DESC, id DESC
```

Un ordre par défaut est défini même sans paramètre `sort`.

**Vérifiable par :** toute requête de liste comporte la clé primaire comme dernier critère de tri.

---

### R-COL-04 — Choisir la pagination selon le volume
**SHOULD**

| Stratégie | Paramètres | Quand |
|---|---|---|
| **Offset / page** | `page`, `size` (ou `offset`, `limit`) | Petits jeux (< ~10 000), besoin d'accès direct à la page N, interface avec numéros de pages |
| **Curseur (keyset)** | `cursor`, `size` | Gros volumes, données insérées en continu, flux temporel, export |

La pagination par offset a deux défauts structurels : `OFFSET 100000` coûte cher en base, et
toute insertion concurrente décale les pages (éléments vus deux fois ou jamais). Le curseur
encode la position dans l'ordre de tri (opaque, base64) et n'a aucun de ces défauts — au prix de
l'impossibilité de sauter à une page arbitraire.

restfulapi.net ne traite que l'offset : c'est une lacune, pas une préconisation.

**Vérifiable par :** les collections susceptibles de dépasser quelques milliers d'éléments
exposent une pagination par curseur.

---

### R-COL-05 — Liens de navigation dans `Link` **et** dans le corps
**SHOULD**

En-tête normalisé (RFC 8288), relations IANA `self`, `first`, `prev`, `next`, `last` :

```http
Link: </tickets?page=2&size=20>; rel="self",
      </tickets?page=1&size=20>; rel="prev",
      </tickets?page=3&size=20>; rel="next"
```

Dupliquer dans le corps facilite la vie des clients navigateur, qui accèdent mal aux en-têtes :

```json
{
  "data": [ ... ],
  "page": { "size": 20, "number": 2, "totalElements": 54, "totalPages": 3 },
  "links": { "self": "...", "prev": "...", "next": "..." }
}
```

`prev` est absent sur la première page, `next` sur la dernière. **L'absence de `next` est le seul
signal fiable de fin de collection** — ne pas exiger du client qu'il calcule.

**Vérifiable par :** la dernière page ne contient pas de relation `next`.

---

### R-COL-06 — `totalCount` est optionnel et peut être coûteux
**MAY**

Un `COUNT(*)` sur une grande table filtrée peut dominer le temps de réponse. Options :
- ne pas le renvoyer (le client utilise `next`) ;
- le renvoyer seulement sur demande (`?includeTotal=true`) ;
- renvoyer une estimation explicitement nommée (`totalEstimate`).

Incompatible par nature avec la pagination par curseur.

**Vérifiable par :** le total n'est calculé que lorsqu'il est demandé, ou est documenté comme
approximatif.

---

### R-COL-07 — Filtres sur liste blanche, jamais de passe-plat
**MUST**

Chaque champ filtrable, chaque opérateur et chaque champ triable sont **déclarés explicitement**.
Un champ ou un opérateur inconnu → `400`.

```
✅ GET /tickets?status=open&priority=high&createdAfter=2026-01-01
❌ GET /tickets?filter=status eq 'open' and (priority gt 3)   ← mini-langage à parser
❌ GET /tickets?where=1=1;DROP TABLE tickets
```

Un mini-langage de filtrage (style OData/RESTCONF) est une surface d'attaque (injection,
requêtes pathologiques) et un coût de maintenance durable. Ne l'adopter que si le besoin est
avéré, avec un parseur strict, une liste blanche de champs et une limite de profondeur.

> ⚠️ restfulapi.net indique que l'opérateur `eq` « devrait exécuter une requête LIKE » : c'est
> faux, `eq` est une égalité stricte. Confondre les deux produit des résultats inattendus et des
> parcours de table complets.

**Vérifiable par :** le tri et le filtrage passent par une table de correspondance nom public →
colonne, sans concaténation de chaîne vers SQL/JPQL.

---

### R-COL-08 — Tri : une syntaxe unique, des champs autorisés
**MUST**

Choisir **une** syntaxe et la documenter :

```
?sort=-createdAt,title        (préfixe '-' pour descendant)   ← recommandé, non ambigu en URL
?sort=createdAt:desc,title:asc
```

Champ non triable → `400` (ou `422`) avec un `problem+json` listant les champs autorisés.

**Vérifiable par :** `?sort=champInexistant` renvoie une erreur, jamais un tri silencieusement
ignoré.

---

### R-COL-09 — Définir le comportement face à un paramètre inconnu
**MUST**

Deux politiques défendables :
- **Strict** — paramètre inconnu → `400`. Détecte les fautes de frappe côté client.
- **Tolérant** — paramètre inconnu ignoré. Facilite l'évolution.

Le mode strict est recommandé pour les paramètres **de filtrage** (un filtre ignoré renvoie
silencieusement trop de données — un risque de fuite). Quelle que soit la politique, elle est
uniforme et documentée.

**Vérifiable par :** un test envoie un paramètre inconnu et vérifie le comportement documenté.

---

### R-COL-10 — Projection de champs pour les charges utiles lourdes
**SHOULD**

```
GET /tickets?fields=id,title,status
```

Réduit la bande passante et évite au client de multiplier les appels. Les champs demandés sont
validés contre la liste blanche de `R-COL-07`. `Vary` n'est pas concerné (la variation est dans
l'URI), mais la clé de cache l'est.

**Vérifiable par :** `fields` n'accepte que des champs déclarés.

---

### R-COL-11 — Prévenir le problème N+1 côté serveur
**SHOULD**

Une collection qui charge ses relations élément par élément effondre les performances sous charge.
Côté conception d'API, deux leviers :
- **inclusion contrôlée** : `GET /tickets?include=assignee,category`, avec liste blanche et
  profondeur limitée à 1 ;
- **chargement groupé** côté serveur (`JOIN FETCH`, batch loader) dès qu'une relation est incluse.

**Vérifiable par :** un test de charge sur une liste de 100 éléments n'émet pas 100 requêtes SQL.
