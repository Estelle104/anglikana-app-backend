# 11 — Opérations asynchrones et tâches longues

Base : RFC 9110 §15.3.3 (`202`), §15.4.4 (`303`), restfulapi.net/rest-api-design-for-long-running-tasks.

Une requête HTTP ne doit pas rester ouverte au-delà de quelques secondes : les proxys, passerelles
et équilibreurs coupent, et le client ne sait alors pas si l'opération a eu lieu.

---

### R-ASY-01 — Au-delà de quelques secondes : `202` + ressource de suivi
**MUST**

```http
POST /exports
Idempotency-Key: "01J8XK..."

HTTP/1.1 202 Accepted
Location: /jobs/9f2c
Content-Type: application/json
{ "id": "9f2c", "status": "pending", "createdAt": "2026-03-14T09:30:00Z" }
```

`202` **DOIT** s'accompagner d'un moyen de suivre l'avancement — sans quoi le client n'a aucun
recours. `Location` pointe vers la ressource de job.

**Vérifiable par :** toute réponse `202` porte un `Location` déréférençable.

---

### R-ASY-02 — Le job est une ressource de plein droit
**MUST**

```http
GET /jobs/9f2c

HTTP/1.1 200 OK
Retry-After: 5
{
  "id": "9f2c",
  "status": "running",
  "progress": 0.42,
  "createdAt": "2026-03-14T09:30:00Z",
  "startedAt": "2026-03-14T09:30:02Z"
}
```

États normalisés et fermés : `pending`, `running`, `succeeded`, `failed`, `cancelled`.

| Fin | Réponse du `GET /jobs/{id}` |
|---|---|
| Succès | `200` avec `status: "succeeded"` + `result` ou lien vers la ressource produite |
| Succès, ressource créée | `303 See Other` + `Location: /exports/17` (au choix, documenté) |
| Échec | `200` avec `status: "failed"` + un objet `error` au format RFC 9457 |

⛔ Un job **terminé en échec** renvoie `200` : la requête de consultation a réussi. Le `problem+json`
porte l'échec **du traitement**, pas de la requête HTTP.

**Vérifiable par :** l'énumération des statuts est fermée et documentée ; l'échec métier est décrit
au format `problem+json` dans le corps.

---

### R-ASY-03 — Le polling est guidé par `Retry-After`
**SHOULD**

Le serveur indique l'intervalle d'interrogation ; le client le respecte et applique un backoff.
Sans cela, mille clients interrogent chaque seconde le job qu'ils viennent de créer.

**Vérifiable par :** les réponses de job non terminé portent `Retry-After`.

---

### R-ASY-04 — Jobs idempotents et annulables
**SHOULD**

- Création protégée par `Idempotency-Key` (`R-IDE-02`) : un rejeu retourne le job existant,
  ne crée pas un second traitement.
- Annulation exposée comme transition : `POST /jobs/9f2c/cancellation` ou
  `DELETE /jobs/9f2c` → `202`/`204`.
- Rétention documentée : au bout de combien de temps le job disparaît (`404` ou `410`).

**Vérifiable par :** deux créations avec la même clé renvoient le même identifiant de job.

---

### R-ASY-05 — Pas de long polling ni de requête maintenue ouverte
**MUST NOT**

Ne pas bloquer une requête HTTP en attendant la fin d'un traitement. Pour du temps réel, utiliser
un canal prévu pour : SSE (`text/event-stream`), WebSocket, ou webhook.

**Vérifiable par :** aucun handler n'attend sur un verrou ou une file au-delà du timeout de
requête configuré.

---

### R-ASY-06 — Webhooks sortants : signés, rejouables, idempotents côté receveur
**MUST**

Émettre un webhook, c'est faire d'un tiers une dépendance ; les règles sont symétriques.

| Exigence | Détail |
|---|---|
| Signature | HMAC-SHA256 du corps brut + horodatage, dans un en-tête dédié. Le receveur vérifie **avant** de parser. |
| Anti-rejeu | Horodatage signé + fenêtre de tolérance (5 min) + identifiant d'événement unique mémorisé côté receveur |
| Identité d'événement | `id` unique et stable : la livraison est **au moins une fois**, pas exactement une fois |
| Rejeu | Backoff exponentiel, plafond, file de lettres mortes, endpoint de rejeu manuel |
| Cible | URL validée contre les règles SSRF (`R-SEC-14`) |
| Contenu | Événement mince (identifiants + type) plutôt que copie complète de l'état — le receveur relit l'API |

Côté receveur : répondre `2xx` **immédiatement** et traiter en arrière-plan ; tout traitement
synchrone lourd provoque des rejeux.

**Vérifiable par :** un test livre deux fois le même événement et vérifie qu'il n'est traité
qu'une fois.

---

### R-ASY-07 — Cohérence à terme : l'annoncer plutôt que la subir
**SHOULD**

Si une écriture n'est pas immédiatement visible en lecture (réplicas, index de recherche,
projections), le contrat doit le dire, et proposer un moyen de vérifier : retour de la
représentation écrite dans la réponse `201`/`200`, jeton de cohérence, ou lecture forcée sur le
primaire.

**Vérifiable par :** la documentation de chaque endpoint de lecture indique s'il est
immédiatement cohérent.
