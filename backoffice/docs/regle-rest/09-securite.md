# 09 — Sécurité

Base : **OWASP API Security Top 10 — 2023**, RFC 9110, RFC 6749/6750, **RFC 9700** (OAuth 2.0
Security BCP, janvier 2025), OWASP ASVS et Cheat Sheets.

> La page *Security Essentials* de restfulapi.net date de 2018 et contient plusieurs conseils
> périmés (jeton dans le champ *username* de Basic Auth, horodatage comme protection anti-rejeu,
> PBKDF2 en premier choix). Ils sont écartés dans `99-recommandations-ecartees.md`.

---

### R-SEC-01 — HTTPS partout, HSTS, aucune écoute en clair
**MUST**

TLS 1.2 minimum, 1.3 recommandé. Rediriger `http://` en `301` vers `https://` et publier :

```http
Strict-Transport-Security: max-age=31536000; includeSubDomains
```

Le chiffrement de transport ne dispense d'aucune autre règle : il protège le canal, pas l'API.

**Vérifiable par :** aucun port en clair exposé ; HSTS présent sur toutes les réponses.

---

### R-SEC-02 — Autorisation au niveau objet, à chaque requête (API1:2023 — BOLA)
**MUST**

**La faille n°1 des API.** À chaque accès à une ressource identifiée, vérifier que l'appelant a le
droit **sur cet objet précis** — pas seulement qu'il est authentifié, pas seulement qu'il a le rôle.

```
GET /tickets/42     → l'appelant a-t-il le droit sur LE ticket 42 ?
```

- Le contrôle se fait côté serveur, à partir de l'identité issue du jeton — **jamais** d'un
  paramètre de requête ou de corps (`?userId=`, `"ownerId":`).
- Idéalement porté par la couche d'accès aux données (filtre systématique par périmètre), afin
  qu'un oubli de contrôle ne puisse pas se produire dans un contrôleur.

**Vérifiable par :** pour chaque endpoint paramétré, un test avec un compte d'un autre périmètre
attend `404`/`403`.

---

### R-SEC-03 — Autorisation au niveau fonction (API5:2023 — BFLA)
**MUST**

Les endpoints d'administration ne sont pas protégés par l'obscurité de leur URI. Politique par
défaut **deny** : tout endpoint non explicitement ouvert est refusé.

Attention aux méthodes : protéger `GET /users` et oublier `DELETE /users/{id}` est le cas type.

**Vérifiable par :** un inventaire des routes croise chaque méthode avec sa règle d'autorisation ;
aucune ligne vide.

---

### R-SEC-04 — Filtrer les propriétés en entrée et en sortie (API3:2023)
**MUST**

Voir `R-REP-10`. Deux directions, deux risques :
- **Entrée** — *mass assignment* : interdire la liaison automatique des champs. Liste blanche,
  `additionalProperties: false`.
- **Sortie** — sérialiser un DTO, jamais l'entité. Ne pas compter sur le client pour « ne pas
  afficher » un champ renvoyé.

**Vérifiable par :** les schémas d'entrée refusent les champs inconnus ; aucune réponse ne
contient de champ absent du contrat.

---

### R-SEC-05 — Authentification par jeton porteur dans `Authorization`
**MUST**

```http
Authorization: Bearer eyJhbGciOiJSUzI1NiIsInR5cCI6IkpXVCJ9...
```

- Jamais de jeton dans l'URI (`R-URI-08`), ni dans un en-tête maison (`X-Api-Token`), ni glissé
  dans le champ *username* de Basic Auth.
- Basic Auth n'est acceptable que pour des appels serveur-à-serveur internes, avec des
  identifiants à forte entropie et une rotation.
- Échec d'authentification → `401` + `WWW-Authenticate` (`R-STA-05`).

**Vérifiable par :** aucun endpoint n'accepte de jeton hors de l'en-tête `Authorization`.

---

### R-SEC-06 — Validation stricte des JWT (API2:2023)
**MUST**

À chaque requête, vérifier :

| Contrôle | Détail |
|---|---|
| Signature | Algorithme **attendu imposé par le serveur**, jamais lu depuis l'en-tête du jeton |
| `alg` | `none` refusé ; pas d'acceptation simultanée HMAC/RSA (confusion d'algorithme) |
| `iss` | Émetteur attendu |
| `aud` | Cette API est bien le destinataire |
| `exp` / `nbf` | Validité temporelle, tolérance d'horloge minimale |
| Clé | Récupérée via JWKS avec rotation, mise en cache bornée |

Durée de vie courte (minutes), rafraîchissement par *refresh token* à usage unique avec détection
de rejeu (RFC 9700 §4.14). Aucun secret ni donnée personnelle dans la charge utile du JWT :
elle est lisible par quiconque.

**Vérifiable par :** des tests négatifs couvrent `alg:none`, signature invalide, `exp` dépassé,
`aud` incorrect.

---

### R-SEC-07 — État côté client, pas de session serveur
**MUST**

Contrainte REST de sans-état : chaque requête porte de quoi être authentifiée et autorisée. Pas de
session collante côté serveur, ce qui préserve la scalabilité horizontale et supprime une classe
entière d'attaques de fixation de session.

Si des cookies sont utilisés (client navigateur), alors : `Secure`, `HttpOnly`,
`SameSite=Lax`/`Strict`, et **protection CSRF explicite** — les cookies réintroduisent ce risque
que les jetons porteurs n'ont pas.

**Vérifiable par :** l'API répond identiquement quel que soit le nœud qui traite la requête.

---

### R-SEC-08 — Limitation de débit et bornage des ressources (API4:2023)
**MUST**

Plusieurs niveaux cumulés : par jeton/utilisateur, par IP, global.

```http
HTTP/1.1 429 Too Many Requests
Retry-After: 30
```

À compléter par des bornes structurelles, souvent oubliées :

| Borne | Valeur type |
|---|---|
| Taille du corps de requête | 1 Mo (`413` au-delà) |
| Taille de page | `R-COL-02` |
| Profondeur/taille du JSON entrant | Bornée (évite les bombes de parsing) |
| Timeout d'exécution par requête | Quelques secondes |
| Nombre de fichiers / taille d'upload | Explicite |

**En-têtes de quota** : la spécification IETF (`RateLimit` et `RateLimit-Policy`, champs
structurés) est encore un Internet-Draft ; les formats `X-RateLimit-*` sont des usages
propriétaires. Choisir un format, le **documenter**, et prévoir de migrer. Seul `Retry-After` est
normalisé et obligatoire.

**Vérifiable par :** un test de charge déclenche `429` avec `Retry-After` ; un corps de 10 Mo
renvoie `413`.

---

### R-SEC-09 — Valider toute entrée contre un schéma
**MUST**

Validation en frontière, avant toute logique métier : type, format, longueur, plage, énumération.
Pilotée par schéma (OpenAPI/JSON Schema) plutôt que par du code impératif dispersé.

S'applique aussi aux paramètres de requête, aux en-têtes exploités et aux noms de fichiers
d'upload.

La validation d'entrée **ne remplace pas** les requêtes paramétrées : contre l'injection SQL,
c'est le *binding* qui protège, pas l'échappement.

**Vérifiable par :** aucune concaténation de chaîne vers une requête SQL/JPQL/NoSQL ; tout
endpoint déclare un schéma d'entrée.

---

### R-SEC-10 — Hachage de mots de passe : Argon2id en premier choix
**MUST**

Ordre de préférence OWASP : **Argon2id**, puis **scrypt**, puis **bcrypt**, et PBKDF2-HMAC-SHA256
en dernier recours (contraintes FIPS). Paramètres de coût revus périodiquement.

⛔ Jamais MD5, SHA-1, SHA-256 nu, ni de sel maison.

**Vérifiable par :** une seule fonction de hachage dans la base de code, paramétrée et testée.

---

### R-SEC-11 — En-têtes de sécurité et CORS restrictif (API8:2023)
**MUST**

```http
X-Content-Type-Options: nosniff
Strict-Transport-Security: max-age=31536000; includeSubDomains
Cache-Control: no-store            (sur les réponses sensibles)
Content-Security-Policy: default-src 'none'; frame-ancestors 'none'
```

CORS :
- Liste blanche d'origines. **Jamais** `Access-Control-Allow-Origin: *` avec
  `Access-Control-Allow-Credentials: true` — combinaison interdite par la spécification et
  systématiquement exploitée.
- Ne jamais renvoyer en écho l'en-tête `Origin` reçu sans validation.
- Restreindre méthodes et en-têtes autorisés ; `Vary: Origin`.

**Vérifiable par :** un test envoie une `Origin` non autorisée et vérifie l'absence d'en-têtes
CORS permissifs.

---

### R-SEC-12 — Journaliser sans fuiter, alerter sur l'anormal (API9/API8)
**MUST**

- Journaliser : horodatage, identité, endpoint, statut, latence, identifiant de corrélation,
  **échecs d'authentification et d'autorisation**.
- Ne jamais journaliser : jetons, mots de passe, `Authorization`, corps contenant des données
  personnelles, numéros complets de carte.
- Alerter sur les pics de `401`/`403`/`429` et sur les accès hors périmètre — c'est ainsi que
  se détecte une exploitation BOLA.

**Vérifiable par :** un scan des logs sur un jeu de tests ne trouve aucun secret.

---

### R-SEC-13 — Inventaire et retrait des versions obsolètes (API9:2023)
**MUST**

Les anciennes versions d'API, les environnements de recette exposés et les endpoints « oubliés »
sont attaqués en priorité : ils ne reçoivent plus les correctifs.

- Inventaire à jour de toutes les versions et environnements exposés, avec leur propriétaire.
- Documentation générée depuis le code, pas maintenue à la main.
- Date de retrait planifiée et **appliquée** (`R-VER-05`).

**Vérifiable par :** chaque endpoint déployé figure dans la spécification OpenAPI publiée.

---

### R-SEC-14 — Appels sortants : SSRF et consommation d'API tierces (API7/API10:2023)
**MUST**

Toute URL fournie par un client et appelée par le serveur (webhook, import depuis URL, aperçu de
lien) est une faille SSRF potentielle.

- Liste blanche de schémas (`https` uniquement) et de domaines ; résolution DNS validée contre
  les plages privées (`127.0.0.0/8`, `10/8`, `169.254.169.254`…), **après** résolution pour éviter
  le rebinding.
- Redirections non suivies automatiquement, ou revalidées à chaque saut.
- Timeouts, taille de réponse bornée, disjoncteur.
- Les données reçues d'une API tierce sont **non fiables** : valider comme une entrée utilisateur.

**Vérifiable par :** un test soumet `http://169.254.169.254/` et vérifie le refus.
