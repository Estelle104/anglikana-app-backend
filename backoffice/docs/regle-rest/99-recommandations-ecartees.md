# 99 — Recommandations écartées

Ce fichier documente l'**étape de tri** : ce qui, dans restfulapi.net, a été rejeté, nuancé ou
corrigé après confrontation aux spécifications en vigueur — et pourquoi.

Il a deux usages :
1. éviter qu'un développeur ou un assistant IA ne réintroduise ces conseils en retournant à la
   source ;
2. servir de grille de lecture pour toute autre ressource REST trouvée en ligne, car ces erreurs
   sont massivement recopiées.

Légende : **⛔ Rejeté** · **⚠️ Nuancé** · **🕰️ Périmé**

---

## A. Références normatives obsolètes

### A1 · 🕰️ Citations de la RFC 2616 et des RFC 723x

restfulapi.net fonde les pages *HTTP Methods*, *HTTP Status Codes*, *Idempotence* et *Caching*
sur la RFC 2616 (1999) et les RFC 7230-7235 (2014).

**Remplacées depuis juin 2022 :**

| Obsolète | En vigueur |
|---|---|
| RFC 2616, 7230 | RFC 9112 (syntaxe HTTP/1.1) |
| RFC 2616, 7231, 7232, 7233, 7235 | **RFC 9110** (sémantique HTTP) |
| RFC 2616, 7234 | **RFC 9111** (cache) |

**Conséquence :** vocabulaire et définitions périmés (« entity », « Request-URI », formulations
d'idempotence). Toute règle du référentiel a été réalignée sur les RFC 911x.

---

## B. Codes de statut

### B2 · ⛔ Liste de codes propriétaires présentée à plat

La page *HTTP Status Codes* mêle codes IANA et codes propriétaires sans distinction utile :
`420` (Twitter), `444` et `499` (Nginx), `449` et `450` (Microsoft), `418` (poisson d'avril).

**Rejeté.** Une API ne doit émettre que des codes enregistrés (`R-STA-01`). Les clients HTTP,
proxys et bibliothèques ne savent pas interpréter les autres.

### B3 · 🕰️ `422` et `425` étiquetés « WebDAV »

- `422 Unprocessable Content` est **standard depuis la RFC 9110 §15.5.21** — ce n'est plus un
  code WebDAV, et il a été renommé (« Entity » → « Content »).
- `425 Too Early` vient de la **RFC 8470** (données anticipées TLS 1.3), pas de WebDAV.

### B4 · 🕰️ `308` présenté comme « expérimental »

`308 Permanent Redirect` est normalisé par la **RFC 7538** (2015), en piste de standardisation, et
supporté par tous les navigateurs et clients modernes. Il est préférable à `301` pour préserver
la méthode HTTP.

### B5 · 🕰️ Libellés périmés

`413 Request Entity Too Large` → **`413 Content Too Large`** ;
`414 Request-URI Too Long` → **`414 URI Too Long`** (RFC 9110).

### B6 · ⛔ « Une 500 n'est jamais la faute du client, il est donc raisonnable de rejouer »

**Rejeté — conseil dangereux.** Une `500` ou un timeout ne dit rien sur le fait que l'opération
ait été appliquée ou non côté serveur. Rejouer un `POST` non idempotent après une `500` est la
cause classique du double paiement.

**Remplacé par `R-STA-10` et `R-IDE-07` :** rejeu automatique réservé aux méthodes idempotentes
ou aux requêtes portant un `Idempotency-Key`.

---

## C. Méthodes HTTP

### C7 · ⚠️ « PATCH n'est pas idempotent » énoncé sans réserve

La RFC 5789 dit que PATCH n'est **pas nécessairement** idempotent, pas qu'il ne peut pas l'être.
Un merge-patch d'affectation (`{"status":"closed"}`) l'est ; un patch relatif ne l'est pas.

**Nuancé en `R-MET-06`** : éviter les opérations relatives, et l'idempotence est acquise.

### C8 · ⛔ « Transformer `DELETE /item/last` en `POST /item/last`, car POST n'est pas idempotent —
c'est plus proche de la spécification HTTP, donc plus conforme à REST »

**Rejeté : le raisonnement est inversé.** Le problème de `DELETE /item/last` est qu'il désigne une
cible **variable selon l'état**. Choisir une méthode non idempotente pour « légaliser » un
comportement non idempotent ne corrige pas la conception, cela la masque. Et « POST n'est pas
idempotent » n'a rien à voir avec la conformité REST.

**Remplacé par `R-MET-07` :** rendre la cible explicite (`DELETE /queue/items/{id}`), ou réifier
l'opération (`POST /queue/pop`) en assumant qu'il s'agit d'une action, pas d'une suppression.

### C9 · ⚠️ « Le second DELETE renvoie 404 » présenté comme la règle

Présenté comme une conséquence nécessaire, alors que `204` sur les appels suivants est tout aussi
valide. L'idempotence porte sur **l'effet serveur**, pas sur l'égalité des réponses (`R-IDE-01`).

**Nuancé en `R-MET-07` :** deux politiques acceptables, à choisir et documenter.

### C10 · 🕰️ Mises en garde sur le support de PATCH

« IE8, PHP, Tomcat, Django ont un support manquant ou cassé de PATCH. » Obsolète : PATCH est
supporté partout depuis longtemps. Ce paragraphe dissuade à tort d'utiliser la bonne méthode.

### C11 · ⛔ JSON Patch présenté comme « la spécification HTTP »

La page introduit la liste d'opérations `add/remove/replace/move/copy/test` par « il peut y avoir
les opérations suivantes, selon la spécification HTTP ». Faux : c'est **JSON Patch, RFC 6902**,
une spécification distincte, et ce n'est qu'un format de patch parmi d'autres
(`application/merge-patch+json`, RFC 7396, est souvent plus adapté).

**Corrigé en `R-MET-05` :** le format de patch est explicite et validé, `415` sinon.

### C12 · ⚠️ Rien sur l'absence de corps en `GET`

La RFC 9110 §9.3.1 précise que le contenu d'un `GET` n'a pas de sémantique définie. Point non
couvert par la source ; ajouté en `R-MET-02`.

---

## D. Pagination, tri, filtrage

### D13 · ⛔ « L'API ne devrait pas imposer de limite dure à la taille de page »

Citation de la source : *« The API should not enforce a hard limit on the page size. »*

**Rejeté — c'est une faille de disponibilité.** Un seul `?size=1000000` suffit à saturer la
mémoire du serveur et la base. Correspond à **OWASP API4:2023 — Unrestricted Resource Consumption**.
Les guidelines Microsoft et Google AIP-158 imposent au contraire un plafond serveur.

**Remplacé par `R-COL-02` :** défaut + maximum + comportement au-delà, documentés.

### D14 · ⛔ RFC 8040 invoquée comme autorité générale sur les API REST

La page appuie ses règles de paramètres de requête (« un paramètre inconnu **DOIT** renvoyer 400 »,
« utiliser le paramètre `filter` ») sur la RFC 8040.

**La RFC 8040 est la spécification RESTCONF** : un protocole de configuration d'équipements
réseau, successeur de NETCONF sur HTTP. Ses prescriptions valent pour RESTCONF, pas pour une API
métier quelconque.

Les règles elles-mêmes ne sont pas absurdes — mais ce sont des **choix de conception**, pas des
obligations normatives. Traités comme tels en `R-COL-09`.

### D15 · ⛔ « L'opérateur `eq` devrait exécuter une requête LIKE dans la base »

**Rejeté — factuellement faux.** `eq` est une égalité stricte, dans toutes les grammaires de
filtrage (OData, RESTCONF, Microsoft Graph). Confondre `eq` et `LIKE` produit des résultats
inattendus et des parcours complets de table. La recherche partielle relève d'un opérateur
distinct (`contains`, `startsWith`) ou d'un paramètre `q` dédié.

### D16 · ⚠️ Mini-langage de filtrage recommandé sans réserve

`?filter=(author eq 'X' or name eq 'Y') and price lt 2.55` implique d'écrire un parseur d'expressions
exposé à l'extérieur : surface d'injection, requêtes pathologiques, coût de maintenance durable.
La source mentionne la sanitisation en une phrase finale, sans en tirer de règle.

**Nuancé en `R-COL-07` :** filtres sur liste blanche par défaut ; mini-langage seulement si le
besoin est avéré, avec parseur strict et limites.

### D17 · ⛔ En-têtes `X-Total-Items`, `X-Page`, `X-Page-Size`, `X-Total-Pages`

Le préfixe `X-` pour les en-têtes non standard est **déprécié depuis la RFC 6648** (2012).
Ces en-têtes ne sont par ailleurs définis nulle part : chaque API les nomme autrement.

**Remplacé par `R-COL-05` :** `Link` (RFC 8288) pour la navigation, métadonnées de pagination
dans le corps.

### D18 · ⚠️ Pagination par curseur absente

La source ne traite que la pagination par offset, en décrivant même un serveur qui « récupère
deux pages via deux requêtes SQL » pour honorer une taille de page supérieure à son défaut.
La pagination par offset dégrade en `O(n)` et perd la cohérence sous insertions concurrentes.

**Ajouté en `R-COL-04`.**

---

## E. Sécurité

### E19 · ⛔ « Le jeton est transmis dans le champ *username* de Basic Auth »

**Rejeté.** Mécanisme daté. Le standard est `Authorization: Bearer <token>` (**RFC 6750**).
Le détournement de Basic Auth complique la gestion des erreurs (`WWW-Authenticate`), déclenche
des fenêtres d'authentification navigateur et brouille les journaux.

**Remplacé par `R-SEC-05`.**

### E20 · ⚠️ « Basic auth est suffisant pour la plupart des API »

À réserver aux appels serveur-à-serveur internes, avec identifiants à forte entropie et rotation.
Pour toute API exposée ou multi-clients : OAuth 2.0 / OIDC avec jetons à durée de vie courte,
conformément à **RFC 9700** (BCP OAuth 2.0 Security, janvier 2025).

### E21 · ⛔ « Ajouter un horodatage en en-tête empêche les attaques par rejeu »

**Rejeté — faux sentiment de sécurité.** Un horodatage **non signé** est modifiable par
l'attaquant : il suffit de le mettre à jour avant de rejouer. Un anti-rejeu réel exige un
horodatage **inclus dans une signature** (HMAC/mTLS), un identifiant de requête unique mémorisé
côté serveur, et une fenêtre de tolérance.

**Remplacé par `R-IDE-02`/`R-IDE-03` (déduplication métier) et `R-ASY-06` (webhooks signés).**

### E22 · 🕰️ « PBKDF2, bcrypt, scrypt » — ordre de préférence dépassé

L'ordre OWASP actuel est **Argon2id** d'abord, puis scrypt, puis bcrypt, PBKDF2 en dernier recours
(contraintes FIPS). La page renvoie en outre vers un article intitulé « MD5, SHA, PBKDF2, bcrypt »,
qui met des fonctions inadaptées au hachage de mots de passe sur le même plan.

**Remplacé par `R-SEC-10`.**

### E23 · ⚠️ Sécurité fondée sur les principes Saltzer & Schroeder (1975)

Excellents principes, toujours valides — mais ce sont des principes généraux, pas une checklist
API. La page ne mentionne ni BOLA, ni BFLA, ni mass assignment, qui sont les trois premières
causes réelles de compromission d'API.

**Complété par `09-securite.md`, aligné sur OWASP API Security Top 10 — 2023.**

---

## F. Cache

### F24 · 🕰️ « Pour signifier qu'une représentation n'expire jamais, mettre `Expires` à un an »

Conseil hérité de la RFC 2616. `Expires` est un mécanisme de repli ; `Cache-Control: max-age`
est prioritaire (RFC 9111 §5.3) et plus lisible. Poser une expiration à un an sur une donnée
d'API est par ailleurs presque toujours une erreur : rien ne permet de purger ensuite.

**Remplacé par `R-CAC-05`.**

### F25 · ⚠️ Rien sur `private`/`no-store` pour les réponses authentifiées

La page décrit `Expires`, `Cache-Control`, `ETag` et `Last-Modified`, mais ne traite pas le cas
le plus dangereux : une réponse authentifiée stockée dans un cache partagé et servie à un autre
utilisateur.

**Ajouté en `R-CAC-02`** (règle la plus importante du chapitre cache).

### F26 · ⚠️ `Vary` absent de la page *Caching*

Mentionné seulement dans un tableau de la page *Best Practices*. C'est pourtant l'en-tête qui
empêche un cache de servir la mauvaise variante. **Ajouté en `R-REP-04` et `R-CAC-04`.**

---

## G. Conception générale

### G27 · ⚠️ « Créer beaucoup de types de média personnalisés, un par ressource »

Cohérent avec la vision de Fielding, mais coûteux en pratique : outillage, passerelles,
générateurs de clients, documentation. Peu d'API publiques majeures le font.

**Nuancé en `R-REP-11` :** `application/json` par défaut, types spécifiques seulement lorsqu'ils
portent une sémantique de traitement réelle.

### G28 · ⚠️ « `GET /orders/{orderId}?userId=123` — à ne pas utiliser »

La page oppose cette forme à `/users/{userId}/orders/{orderId}`, présenté comme seul correct.
En réalité, si une commande a une identité propre, `/orders/{orderId}` **sans** le parent est
souvent le meilleur choix : URI plus courte, une seule adresse canonique, pas de duplication de
la même ressource sous plusieurs chemins. L'imbrication profonde a un coût réel.

**Nuancé en `R-URI-03` :** imbrication justifiée seulement si la sous-ressource n'a pas
d'existence propre ; au plus deux niveaux.

### G29 · ⚠️ Méthodes personnalisées Google (`/resource:action`) mentionnées sans position

La page renvoie à la convention Google sans trancher. Convention cohérente **dans l'écosystème
Google Cloud**, mais qui introduit une syntaxe inhabituelle dans une API qui ne suit pas le reste
des AIP.

**Position prise en `R-URI-10` :** réification (`POST /tickets/42/escalations`) de préférence ;
sous-ressource d'action nommée si l'équipe préfère, une seule convention pour toute l'API.

### G30 · ⚠️ HATEOAS présenté comme obligatoire, mais jamais opérationnalisé

Le site relaie la position de Fielding (« sans hypermédia, ce n'est pas du REST ») tout en
publiant des exemples de niveau 2 partout ailleurs. Aucune règle actionnable n'en découle.

**Position assumée en `12-hypermedia.md` :** niveau 2 comme plancher obligatoire, niveau 3
optionnel et justifié par domaine.

---

## H. Sujets absents de la source

Lacunes comblées par ce référentiel. Ce sont, en pratique, les sujets qui coûtent le plus cher
lorsqu'ils sont découverts en production.

| Sujet manquant | Où il est traité ici |
|---|---|
| Format d'erreur normalisé (**RFC 9457**) | `05-erreurs.md` — la lacune la plus coûteuse |
| Contrôle de concurrence (`ETag` + `If-Match`, `412`/`428`) | `R-IDE-04`, `R-IDE-05` |
| `Idempotency-Key` sur les `POST` critiques | `R-IDE-02`, `R-IDE-03` |
| Pagination par curseur | `R-COL-04` |
| Plafond serveur de taille de page | `R-COL-02` |
| BOLA / BFLA / mass assignment (OWASP 2023) | `R-SEC-02`, `R-SEC-03`, `R-SEC-04` |
| SSRF sur URL fournies par le client | `R-SEC-14` |
| Cache des réponses authentifiées | `R-CAC-02` |
| Dépréciation protocolaire (`Deprecation`, `Sunset`) | `R-VER-05` |
| Compatibilité ascendante / clients tolérants | `R-VER-03` |
| Sécurité des webhooks sortants | `R-ASY-06` |
| Problème N+1 côté conception d'API | `R-COL-11` |
| Format de date normalisé | `R-REP-06` |
| Précision numérique (montants, identifiants longs) | `R-REP-08` |

---

## I. Note sur les en-têtes de limitation de débit

La page *Rate Limits* présente `RateLimit-Limit` / `RateLimit-Remaining` / `RateLimit-Reset`
comme « le nouveau cadre normalisé », en citant **draft-polli-ratelimit-headers-02**.

État réel : le travail s'est poursuivi au sein du groupe IETF HTTPAPI sous le nom
`draft-ietf-httpapi-ratelimit-headers`, et **le format a changé**. La version courante définit
deux champs structurés, `RateLimit` et `RateLimit-Policy`, et non plus le triplet de 2021 :

```http
RateLimit-Policy: "burst";q=100;w=60, "daily";q=1000;w=86400
RateLimit: "burst";r=42;t=28
```

Ce document reste un **Internet-Draft** : il n'est pas citable comme standard et peut encore
évoluer. Les formats `X-RateLimit-*` sont, eux, purement propriétaires.

**Conclusion retenue (`R-SEC-08`) :** seul `Retry-After` est normalisé et obligatoire sur `429` et
`503`. Pour le reste, choisir un format, le documenter explicitement, et prévoir la migration
vers la RFC lorsqu'elle paraîtra.
