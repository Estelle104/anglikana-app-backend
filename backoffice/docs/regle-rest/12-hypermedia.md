# 12 — Hypermedia et liens

Base : dissertation de Roy Fielding (2000), *REST APIs must be hypertext-driven* (Fielding, 2008),
RFC 8288 (`Link`), modèle de maturité de Richardson.

---

## Position retenue

Fielding est sans ambiguïté : sans hypermédia, ce n'est pas du REST. restfulapi.net relaie cette
position tout en admettant qu'elle est rarement appliquée.

La position pragmatique de ce référentiel :

| Niveau Richardson | Contenu | Exigence |
|---|---|---|
| 0 | Un seul endpoint, RPC sur HTTP | Refusé |
| 1 | Ressources identifiées par URI | Insuffisant |
| **2** | **Ressources + méthodes HTTP + codes de statut corrects** | **Plancher obligatoire** |
| 3 | HATEOAS — transitions pilotées par les liens | Optionnel, par domaine |

Le niveau 2 couvre l'essentiel du bénéfice (cache, idempotence, outillage, lisibilité) pour un
coût faible. Le niveau 3 apporte un vrai gain sur les **machines à états métier** et les APIs
publiques à longue durée de vie, et peu ailleurs — d'autant que les clients générés ignorent en
pratique les liens et codent les URI en dur, ce qui annule le découplage visé.

Ne pas prétendre faire du HATEOAS : soit on l'implémente réellement et les clients le suivent,
soit on assume le niveau 2.

---

### R-HYP-01 — Le niveau 2 est le plancher
**MUST**

Ressources nommées (`01-*`), méthodes correctes (`02-*`), codes de statut corrects (`03-*`).
Une API qui fait `POST /api` avec un champ `action` dans le corps ne relève pas de ce référentiel.

**Vérifiable par :** les règles `R-URI-*`, `R-MET-*` et `R-STA-*` passent.

---

### R-HYP-02 — Lien `self` sur toute ressource
**SHOULD**

```json
{ "id": 42, "title": "…", "links": { "self": "/tickets/42" } }
```

Coût quasi nul, bénéfice réel : un élément extrait d'une collection reste adressable sans que le
client reconstruise l'URI par concaténation.

**Vérifiable par :** chaque ressource sérialisée expose son URI canonique.

---

### R-HYP-03 — Liens de pagination normalisés
**SHOULD**

`Link` (RFC 8288) avec les relations IANA `self`/`first`/`prev`/`next`/`last` — voir `R-COL-05`.
C'est la forme d'hypermédia la plus utile et la plus largement supportée.

**Vérifiable par :** la navigation dans une collection ne nécessite aucune construction d'URI
côté client.

---

### R-HYP-04 — Exposer les transitions d'état autorisées
**SHOULD** pour les ressources à cycle de vie

Plutôt que de dupliquer les règles métier dans chaque client, publier ce qui est possible **pour
cet appelant, sur cette ressource, dans cet état** :

```json
{
  "id": 42,
  "status": "open",
  "links": {
    "self":   { "href": "/tickets/42" },
    "close":  { "href": "/tickets/42/closure", "method": "POST" },
    "assign": { "href": "/tickets/42/assignment", "method": "PUT" }
  }
}
```

L'interface active ou grise ses actions selon la présence des liens. Les droits et la machine à
états restent d'un seul côté.

⚠️ La présence d'un lien n'est **pas** un contrôle d'accès : le serveur revérifie à l'exécution
(`R-SEC-02`, `R-SEC-03`).

**Vérifiable par :** un appelant sans droit de clôture ne reçoit pas le lien `close` — **et**
reçoit `403` s'il appelle quand même.

---

### R-HYP-05 — Si hypermédia, alors format standard
**SHOULD**

Ne pas inventer un format de liens maison. Choisir :

| Format | Type de média | Caractère |
|---|---|---|
| **HAL** | `application/hal+json` | Minimal, `_links`/`_embedded`, facile à adopter |
| **JSON:API** | `application/vnd.api+json` | Complet : liens, relations, inclusion, pagination, erreurs. Verbeux. |
| **Siren** | `application/vnd.siren+json` | Actions et champs de formulaire décrits |

Un format standard apporte des bibliothèques clientes, une documentation externe et une sémantique
partagée des relations.

**Vérifiable par :** les liens suivent un format publié, avec le type de média correspondant.

---

### R-HYP-06 — Un point d'entrée unique et documenté
**MAY**

```http
GET /

{ "links": {
    "tickets": "/tickets",
    "users":   "/users",
    "docs":    "https://docs.example.com" } }
```

Utile sur une API publique ; superflu sur une API interne dont les clients sont générés depuis
OpenAPI.

**Vérifiable par :** la racine répond autre chose que `404`.
