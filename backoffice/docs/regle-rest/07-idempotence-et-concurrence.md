# 07 — Idempotence et accès concurrent

Base : RFC 9110 §9.2.2 (idempotence), §13 et §15.5.13 (requêtes conditionnelles),
draft-ietf-httpapi-idempotency-key-header (IETF, en cours).

---

### R-IDE-01 — L'idempotence porte sur l'effet serveur, pas sur la réponse
**MUST**

Définition RFC 9110 : une méthode est idempotente si **l'effet voulu sur le serveur** de plusieurs
requêtes identiques est celui d'une seule. Le code de statut peut différer d'un appel à l'autre.

Conséquence : un `DELETE` qui renvoie `204` puis `404` **reste idempotent**. Ce point est souvent
présenté à tort comme une violation de l'idempotence.

**Vérifiable par :** les tests d'idempotence vérifient l'état du système après N appels, pas
l'égalité des réponses.

---

### R-IDE-02 — `Idempotency-Key` sur les `POST` à effet critique
**MUST** pour les opérations financières, l'envoi de messages, la création d'objets à unicité
métier. **SHOULD** ailleurs.

Un client ne peut jamais distinguer « la requête n'est pas arrivée » de « la réponse s'est perdue ».
Sans clé d'idempotence, tout rejeu après timeout risque un doublon.

```http
POST /payments
Idempotency-Key: "8e03978e-40d5-43e8-bc93-6894a57f9324"
Content-Type: application/json
```

- Clé générée **par le client**, unique par opération métier (UUID/ULID).
- Valeur transportée comme *Structured Field* de type chaîne (guillemets inclus).
- Le serveur documente la durée de rétention (typiquement 24 h à 7 jours).

> Statut : Internet-Draft du groupe HTTPAPI, non encore publié en RFC, mais **standard de fait**
> (Stripe, PayPal, Adyen). Le nom d'en-tête est stable depuis des années : l'adopter tel quel
> plutôt que d'inventer `X-Request-Id`.

**Vérifiable par :** deux `POST` identiques avec la même clé produisent une seule création.

---

### R-IDE-03 — Sémantique serveur de `Idempotency-Key`
**MUST**

| Situation | Réponse |
|---|---|
| Clé inconnue | Traiter normalement, **persister** (clé, empreinte de la requête, statut, corps de réponse) |
| Clé connue, requête **identique**, traitement **terminé** | Rejouer la réponse stockée à l'identique (même statut, même corps) |
| Clé connue, requête **identique**, traitement **en cours** | `409 Conflict` (ou `425`), le client réessaie plus tard |
| Clé connue, requête **différente** | `422` — la clé a été réutilisée avec une autre charge utile |
| Clé absente alors qu'elle est exigée | `400` avec un `problem+json` pointant la documentation |

L'empreinte de requête (hash du corps + méthode + URI) est nécessaire pour détecter le dernier cas.
La persistance de la clé doit être **atomique avec la transaction métier** — sinon la fenêtre
entre les deux réintroduit le doublon.

**Vérifiable par :** un test rejoue la même clé avec un corps différent et attend `422`.

---

### R-IDE-04 — `ETag` sur toute ressource modifiable
**MUST**

```http
HTTP/1.1 200 OK
ETag: "a1b2c3d4"
```

- **ETag fort** (`"abc"`) : dérivé du contenu (hash) ou d'un numéro de version en base.
- **ETag faible** (`W/"abc"`) : équivalence sémantique seulement — ne convient **pas** à
  `If-Match` pour le contrôle de concurrence.

Un numéro de version optimiste (`@Version`) est la source la plus simple et la plus fiable.

**Vérifiable par :** tout `GET` d'une ressource modifiable renvoie un `ETag` fort.

---

### R-IDE-05 — `If-Match` obligatoire sur les écritures concurrentes
**MUST**

Verrouillage optimiste, à la place d'un champ `version` maison dans le corps :

```http
PUT /tickets/42
If-Match: "a1b2c3d4"
```

| Cas | Réponse |
|---|---|
| ETag courant = valeur fournie | Opération effectuée |
| ETag différent | **`412 Precondition Failed`** — le client relit et rejoue |
| `If-Match` absent alors qu'il est exigé | **`428 Precondition Required`** |

`If-None-Match: *` sur un `POST`/`PUT` de création empêche l'écrasement d'une ressource déjà
existante.

**Vérifiable par :** deux `PUT` concurrents avec le même `If-Match` : un `2xx`, un `412`.

---

### R-IDE-06 — Ne pas confondre `409` et `412`
**MUST**

- `412` — conflit de **version** détecté par précondition HTTP (quelqu'un a modifié entre-temps).
- `409` — conflit **d'état métier** : transition interdite, violation d'unicité, ressource
  référencée par une autre.

**Vérifiable par :** les échecs de `If-Match` renvoient `412`, jamais `409`.

---

### R-IDE-07 — Politique de rejeu explicite côté client
**MUST**

| Contexte | Rejeu automatique |
|---|---|
| `GET`, `HEAD`, `OPTIONS`, `PUT`, `DELETE` | Autorisé |
| `POST`/`PATCH` **avec** `Idempotency-Key` | Autorisé |
| `POST`/`PATCH` **sans** clé | **Interdit** |
| `429`, `503` | Autorisé, en respectant `Retry-After` |
| `4xx` autres | Interdit — la requête est fautive, la rejouer ne changera rien |

Backoff exponentiel **avec jitter**, plafond de tentatives, budget de retry global pour éviter
l'effondrement en cascade.

**Vérifiable par :** la configuration du client HTTP conditionne le retry à la méthode et au code.

---

### R-IDE-08 — Les effets de bord externes doivent être déduplicables
**SHOULD**

Une opération idempotente au niveau HTTP peut rester non idempotente en pratique si elle envoie
un e-mail, publie un message ou appelle un service tiers. Dédupliquer ces effets sur la même clé
d'idempotence, ou les produire via un journal transactionnel (*outbox*) rejoué au plus une fois.

**Vérifiable par :** un rejeu avec la même clé n'émet pas un second e-mail ni un second message.
