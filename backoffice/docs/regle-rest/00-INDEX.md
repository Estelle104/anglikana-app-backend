# Règles REST applicables — Index

Référentiel de règles REST **opérationnelles**, destiné à être lu par un développeur
ou injecté comme contexte d'un assistant IA (`AGENTS.md`, `.cursor/rules/`, `CLAUDE.md`,
règles de revue de code).

## Provenance

| Étape | Ce qui a été fait |
|---|---|
| Source primaire | [restfulapi.net](https://restfulapi.net/) — pages *REST*, *Resource Naming*, *HTTP Methods*, *HTTP Status Codes*, *Best Practices*, *Security Essentials*, *Versioning*, *Caching*, *Idempotence*, *Pagination/Sorting/Filtering*, *Rate Limits* |
| Confrontation | RFC 9110/9111/9112, RFC 3986, RFC 9457, RFC 8288, RFC 5789/6902/7396, RFC 6749/6750/9700, RFC 8594/9745, OWASP API Security Top 10 (2023) |
| Tri | Toute recommandation contredite, périmée ou non sourçable a été retirée du corpus et **documentée** dans `99-recommandations-ecartees.md` |

> ⚠️ restfulapi.net cite massivement la RFC 2616 (1999) et les RFC 723x (2014), **toutes obsolètes**
> depuis juin 2022. Les règles ci-dessous sont réalignées sur les RFC 911x.

## Convention de lecture

Chaque règle porte un identifiant stable `R-<THÈME>-<NN>` et un niveau au sens **RFC 2119 / RFC 8174** :

| Niveau | Signification | Traitement en revue de code |
|---|---|---|
| **MUST** / **MUST NOT** | Obligatoire. Violation = bug ou faille. | Bloquant |
| **SHOULD** / **SHOULD NOT** | Fortement recommandé. Dérogation possible **si justifiée en commentaire**. | Commentaire à traiter |
| **MAY** | Optionnel, selon contexte. | Informatif |

Chaque règle contient une section **Vérifiable par** : le critère mécanique permettant à un
humain ou à un outil (lint, test de contrat, revue IA) de trancher.

## Fichiers

| Fichier                                     | Thème                                          | Règles    |
| ------------------------------------------- | ---------------------------------------------- | --------- |
| `01-ressources-et-uri.md`                   | Modèle de ressources, nommage, structure d'URI | `R-URI-*` |
| `02-methodes-http.md`                       | GET/POST/PUT/PATCH/DELETE, sûreté, idempotence | `R-MET-*` |
| `03-codes-statut.md`                        | Codes de statut autorisés et leur sémantique   | `R-STA-*` |
| `04-representations-et-negociation.md`      | JSON, types de média, négociation de contenu   | `R-REP-*` |
| `05-erreurs.md`                             | Format d'erreur normalisé (RFC 9457)           | `R-ERR-*` |
| `06-collections-pagination-tri-filtrage.md` | Listes, pagination, tri, filtres               | `R-COL-*` |
| `07-idempotence-et-concurrence.md`          | Idempotency-Key, ETag, accès concurrent        | `R-IDE-*` |
| `08-cache.md`                               | Cache HTTP, validation conditionnelle          | `R-CAC-*` |
| `09-securite.md`                            | AuthN/AuthZ, OWASP API Top 10                  | `R-SEC-*` |
| `10-versioning-et-evolution.md`             | Versionnage, compatibilité, dépréciation       | `R-VER-*` |
| `11-async-et-taches-longues.md`             | 202, ressources de job, webhooks               | `R-ASY-*` |
| `12-hypermedia.md`                          | Liens, HATEOAS, maturité Richardson            | `R-HYP-*` |
| `99-recommandations-ecartees.md`            | Ce qui a été **rejeté** et pourquoi            | —         |

## Ordre de priorité en cas de conflit

1. **RFC en vigueur** (911x et successeurs)
2. **OWASP API Security Top 10** pour tout ce qui touche à la sécurité
3. Ces règles
4. Conventions locales du projet
5. restfulapi.net et autres blogs

## Instruction d'usage pour un assistant IA

> Lors de la conception, l'implémentation ou la revue d'un endpoint HTTP :
> appliquer toutes les règles `MUST` sans exception ; signaler explicitement chaque `SHOULD`
> non respecté ; citer l'identifiant de règle (`R-XXX-NN`) dans chaque remarque ;
> ne jamais inventer de code de statut, d'en-tête ou de format d'erreur hors de ce référentiel.

## Spécifications de référence

| Sujet | Référence en vigueur | Remplace |
|---|---|---|
| Sémantique HTTP | RFC 9110 | RFC 2616, 7231, 7232, 7233, 7235 |
| Cache HTTP | RFC 9111 | RFC 2616, 7234 |
| Syntaxe HTTP/1.1 | RFC 9112 | RFC 7230 |
| URI | RFC 3986 | — |
| Erreurs d'API | RFC 9457 | RFC 7807 |
| Liens web (`Link`) | RFC 8288 | RFC 5988 |
| PATCH | RFC 5789 (+ RFC 6902, RFC 7396) | — |
| Champs structurés | RFC 9651 | RFC 8941 |
| Bearer token / OAuth 2.0 | RFC 6750, RFC 6749, **RFC 9700** (BCP) | — |
| Dépréciation | RFC 9745 (`Deprecation`), RFC 8594 (`Sunset`) | — |
| Codes 428/429/431/511 | RFC 6585 | — |
| Sécurité API | OWASP API Security Top 10 — 2023 | édition 2019 |
