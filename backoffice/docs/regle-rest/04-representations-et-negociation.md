# 04 — Représentations et négociation de contenu

Base : RFC 9110 §8 et §12, RFC 8259 (JSON), RFC 3339 (dates), registre IANA des types de média.

---

### R-REP-01 — JSON `application/json` en UTF-8 par défaut
**MUST**

`application/json` n'accepte **pas** de paramètre `charset` (RFC 8259 : JSON est UTF-8 par
définition). Écrire `Content-Type: application/json`, pas `application/json; charset=utf-8`.

**Vérifiable par :** toutes les réponses avec corps déclarent `application/json`,
`application/problem+json` ou un type de média explicitement documenté.

---

### R-REP-02 — `Content-Type` sur toute réponse avec corps
**MUST**

Sans `Content-Type`, le client devine — et les navigateurs reniflent le contenu, ce qui ouvre des
vecteurs XSS. Associer systématiquement `X-Content-Type-Options: nosniff` (`R-SEC-11`).

**Vérifiable par :** aucune réponse non vide sans `Content-Type`.

---

### R-REP-03 — Honorer `Accept`, sinon `406`
**SHOULD**

Si aucun type demandé n'est produisible, renvoyer `406`. En pratique, une API qui ne sert que du
JSON peut ignorer `Accept: */*` et servir du JSON.

Le paramètre de qualité `q` (RFC 9110 §12.4.2) ordonne les préférences :
`Accept: application/json;q=0.9, application/xml;q=0.5` → JSON préféré. `q` absent vaut `q=1`.

**Vérifiable par :** un `Accept: application/xml` sur une API JSON-seule renvoie `406`, pas `200`.

---

### R-REP-04 — `Vary` dès qu'un en-tête influence la réponse
**MUST**

Sans `Vary`, un cache partagé peut servir à un client la représentation calculée pour un autre.

```http
Vary: Accept, Accept-Language, Accept-Encoding
```

Si la réponse dépend de l'identité de l'appelant, `Vary: Authorization` **ne suffit pas** :
appliquer `R-CAC-02` (`Cache-Control: private` ou `no-store`).

**Vérifiable par :** toute réponse négociée porte `Vary`.

---

### R-REP-05 — Une seule convention de nommage des champs
**MUST**

`camelCase` ou `snake_case` — choisir, documenter, ne jamais mélanger dans la même API.
Les noms de champs sont sensibles à la casse et font partie du contrat.

**Vérifiable par :** un test de contrat vérifie la convention sur l'ensemble des schémas.

---

### R-REP-06 — Dates en RFC 3339, avec offset, champ typé
**MUST**

```json
{ "createdAt": "2026-03-14T09:30:00Z", "dueDate": "2026-03-20" }
```

- Horodatage → RFC 3339 / ISO 8601 complet avec fuseau ; ce projet échange tout horodatage en UTC, suffixe `Z` (décision du 2026-10-01, `note_backoffice/CLAUDE.md §8.3`) — la conversion en heure locale relève du client.
- Date calendaire sans heure → `YYYY-MM-DD`.
- Jamais de timestamp Unix nu, ni de format local (`14/03/2026`), ni de date sans fuseau.

**Vérifiable par :** tous les champs de date déclarent `format: date-time` ou `format: date`.

---

### R-REP-07 — Objet à la racine, jamais un tableau nu
**MUST**

```json
✅ { "data": [ ... ], "page": { ... } }
❌ [ { ... }, { ... } ]
```

Un tableau racine ne peut pas accueillir de métadonnées (pagination, liens, total) sans changement
cassant, et pose des problèmes historiques de sécurité côté navigateur.

**Vérifiable par :** le schéma racine de toute réponse est de type `object`.

---

### R-REP-08 — Montants et identifiants : pas de flottant
**MUST**

- Montants monétaires : entier en plus petite unité (`"amountMinor": 1299, "currency": "EUR"`)
  ou chaîne décimale (`"amount": "12.99"`). Jamais `12.99` en flottant IEEE 754.
- Identifiants numériques longs : chaîne, car `Number` en JavaScript perd la précision au-delà
  de 2^53.

**Vérifiable par :** aucun champ monétaire ou identifiant déclaré `type: number`.

---

### R-REP-09 — Distinguer `null`, absent et vide — et le documenter
**MUST**

| Forme | Sémantique retenue |
|---|---|
| Champ absent | Non fourni / non modifié (en `PATCH`) |
| `null` | Valeur explicitement vide / à effacer |
| `[]`, `""` | Collection ou chaîne vide, valeur connue |

En sortie, être **cohérent** : ne pas omettre un champ dans une réponse et le mettre à `null`
dans une autre pour la même ressource.

**Vérifiable par :** la politique (omission vs `null`) est la même pour tous les endpoints.

---

### R-REP-10 — Sérialiser un DTO, jamais l'entité de persistance
**MUST**

Exposer directement une entité ORM produit deux failles OWASP API3:2023 :
- **en sortie** — fuite de champs internes (`passwordHash`, `internalNotes`, `deletedAt`) ;
- **en entrée** — *mass assignment* : le client injecte `"role":"admin"` ou `"ownerId":1`.

Règle : liste blanche explicite des champs en entrée **et** en sortie. Tout champ inconnu en
entrée est ignoré ou rejeté en `422` — jamais lié automatiquement.

**Vérifiable par :** aucune classe d'entité n'est annotée pour la sérialisation HTTP ; les
schémas d'entrée déclarent `additionalProperties: false`.

---

### R-REP-11 — Les types de média personnalisés sont l'exception
**SHOULD NOT**

L'idée « un type de média par ressource » (`application/vnd.acme.ticket+json`) est cohérente avec
la vision puriste de REST, mais impose aux clients, aux outils et aux passerelles un coût réel
pour un gain rare.

Utiliser `application/json` pour le cas général, `application/problem+json` pour les erreurs, et
un type spécifique uniquement lorsqu'il apporte une sémantique de traitement réelle
(`application/merge-patch+json`, `application/hal+json`).

**Vérifiable par :** les types `vnd.*` sont justifiés en commentaire ou absents.

---

### R-REP-12 — Compression négociée, jamais imposée
**SHOULD**

Activer `gzip`/`br` sur les réponses volumineuses quand le client envoie `Accept-Encoding`.
Ne jamais compresser une réponse sans négociation. Prudence sur les réponses contenant à la fois
un secret et une entrée contrôlée par l'attaquant (famille BREACH) : pour ces endpoints
(authentification, jetons), désactiver la compression.

**Vérifiable par :** `Content-Encoding` n'apparaît que si `Accept-Encoding` le permettait, et
`Vary: Accept-Encoding` est présent.
