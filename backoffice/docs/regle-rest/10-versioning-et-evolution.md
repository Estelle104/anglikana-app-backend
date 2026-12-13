# 10 — Versionnage et évolution

Base : restfulapi.net/versioning, **RFC 9745** (`Deprecation`, mars 2025), **RFC 8594** (`Sunset`),
Semantic Versioning 2.0.0, Microsoft REST API Guidelines.

---

### R-VER-01 — On ne versionne que sur changement cassant
**MUST**

Sont **cassants** :
- suppression ou renommage d'un endpoint, d'un champ, d'une valeur d'énumération ;
- changement de type d'un champ (`integer` → `string`, scalaire → objet) ;
- ajout d'un champ **obligatoire** en entrée, ou d'une contrainte plus stricte ;
- changement du code de statut ou de la sémantique d'une opération ;
- changement de l'ordre de tri par défaut ou de la taille de page par défaut.

Ne sont **pas** cassants :
- ajout d'un endpoint ;
- ajout d'un champ **optionnel** en entrée ;
- ajout d'un champ en sortie (à condition que les clients soient tolérants — `R-VER-04`) ;
- ajout d'une valeur d'énumération **si** le contrat le prévoyait explicitement.

**Vérifiable par :** un diff de la spécification OpenAPI entre deux versions est analysé
automatiquement à chaque publication.

---

### R-VER-02 — Une seule stratégie de versionnage, version majeure uniquement
**MUST**

Trois approches existent ; elles ne se cumulent pas.

| Stratégie | Exemple | Avantages | Coûts |
|---|---|---|---|
| **URI** (recommandé par défaut) | `/v1/tickets` | Visible, testable au curl, trivial à router et à cacher | Une même ressource a plusieurs URI |
| En-tête dédié | `X-API-Version: 1` | URI stables | Invisible, en-tête non normalisé, cache à configurer via `Vary` |
| Négociation de contenu | `Accept: application/vnd.acme.v1+json` | Le plus conforme à HTTP | Complexité client et outillage réels |

Le versionnage par URI est retenu par la grande majorité des API publiques (Stripe, GitHub,
Google). Seule la **version majeure** apparaît : `/v1`, jamais `/v1.2.3`.

**Vérifiable par :** une seule des trois stratégies est présente dans la base de code.

---

### R-VER-03 — Clients tolérants, serveurs prudents
**MUST**

- **Client** : ignorer silencieusement les champs inconnus en réponse ; ne jamais dépendre de
  l'ordre des clés JSON ; traiter une valeur d'énumération inconnue comme un cas par défaut.
- **Serveur** : ne jamais supprimer ni resserrer un champ dans une version majeure existante.

Sans clients tolérants, tout ajout de champ devient cassant — et la version majeure se multiplie
inutilement.

**Vérifiable par :** un champ ajouté en réponse ne casse aucun test client existant.

---

### R-VER-04 — Deux versions majeures actives au maximum
**SHOULD**

Chaque version en vie a un coût : correctifs de sécurité, tests, documentation, support.
Maintenir N-1 le temps de la migration, puis retirer.

**Vérifiable par :** l'inventaire (`R-SEC-13`) ne liste jamais plus de deux versions majeures
servies en production.

---

### R-VER-05 — Dépréciation annoncée dans le protocole, pas seulement dans un billet de blog
**MUST**

```http
HTTP/1.1 200 OK
Deprecation: @1740787200
Sunset: Sat, 01 Aug 2026 00:00:00 GMT
Link: <https://docs.example.com/migration/v2>; rel="deprecation"; type="text/html"
Link: <https://api.example.com/v2/tickets>; rel="successor-version"
```

- `Deprecation` (RFC 9745) — date à partir de laquelle la ressource est dépréciée, exprimée
  comme date de champ structuré (RFC 9651).
- `Sunset` (RFC 8594) — date à laquelle la ressource cessera de répondre, au format date HTTP.
- `Link; rel="deprecation"` — documentation de migration ; `rel="successor-version"` —
  remplaçant.

Après la date de `Sunset` : `410 Gone` (ou `301` vers le remplaçant), jamais un `404` muet.

Calendrier type : annonce → au moins 6 mois pour une API publique, avec rappels et mesure de
l'usage résiduel avant coupure.

**Vérifiable par :** tout endpoint déprécié renvoie `Deprecation` et `Sunset` ; un tableau de bord
suit les appels résiduels par version.

---

### R-VER-06 — La spécification est produite depuis le code, et publiée
**MUST**

OpenAPI 3.1 généré ou validé en intégration continue. Une documentation rédigée à la main diverge
du code en quelques semaines — et une documentation fausse est pire qu'absente.

La spécification sert aussi de test : contrôle de compatibilité (`R-VER-01`), génération de
clients, validation des requêtes et des réponses en recette.

**Vérifiable par :** la publication échoue si la spécification ne correspond pas aux routes
exposées.

---

### R-VER-07 — Chaque changement est tracé dans un journal
**SHOULD**

Un `CHANGELOG` par version majeure, listant ajouts, dépréciations, retraits, avec les dates de
`Sunset`. C'est ce que les intégrateurs lisent en premier.

**Vérifiable par :** chaque version publiée a une entrée datée.
