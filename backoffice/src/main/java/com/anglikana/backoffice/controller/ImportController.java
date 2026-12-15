package com.anglikana.backoffice.controller;

import com.anglikana.backoffice.config.OpenApiConfig;
import com.anglikana.backoffice.dto.ImportErreurDTO;
import com.anglikana.backoffice.dto.ImportJobDTO;
import com.anglikana.backoffice.dto.PageDTO;
import com.anglikana.backoffice.entity.StatutImport;
import com.anglikana.backoffice.security.LevelRequired;
import com.anglikana.backoffice.security.UtilisateurConnecte;
import com.anglikana.backoffice.service.ImportCsvException;
import com.anglikana.backoffice.service.ImportService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.headers.Header;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/imports")
@Tag(name = "Imports", description = "Import généralisé des données par fichiers CSV (un fichier par table, de role à photo) : "
        + "endpoint unique qui lance un job asynchrone en tout ou rien, puis consultation de l'historique des imports et de "
        + "leurs erreurs. Réservé au niveau 1 (Évêque).")
public class ImportController {

    /** Intervalle de consultation conseillé tant qu'un import n'est pas terminé (en-tête Retry-After). */
    static final String RETRY_AFTER_SECONDES = "2";

    private static final String DESCRIPTION_PAGE = "Numéro de page, à partir de 0";
    private static final String DESCRIPTION_TAILLE = "Taille de page : 20 par défaut, ramenée à 100 au-delà";
    private static final String DESCRIPTION_ID = "Identifiant de l'import";
    private static final MediaType TEXTE = new MediaType(MediaType.TEXT_PLAIN, StandardCharsets.UTF_8);

    private final ImportService importService;

    public ImportController(ImportService importService) {
        this.importService = importService;
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @LevelRequired(1)
    @Operation(summary = "Lancer un import de données",
            description = "Réservé au niveau 1 (Évêque). Endpoint unique de l'import : un ou plusieurs fichiers CSV dans le "
                    + "champ « fichiers », un fichier par table. La table de chaque fichier est détectée par son en-tête (ordre "
                    + "des colonnes libre ; le nom du fichier n'est pas utilisé) et les tables sont traitées dans l'ordre : role, "
                    + "type_ressource, clerge, diocese, region, district, paroisse, eglise, ressource, horaire_culte, photo. "
                    + "Fichiers : UTF-8 (BOM accepté), séparateur virgule, 1 Mo et 10 000 lignes au plus chacun. La colonne id "
                    + "ne sert qu'à relier les fichiers entre eux (les identifiants sont générés) ; une référence vise le fichier "
                    + "de sa table s'il est envoyé, sinon une ligne active déjà en base. Rôles et types de ressource déjà en base "
                    + "(même niveau, même nom) sont réutilisés ; les autres lignes sont créées, jamais modifiées, et un doublon "
                    + "est une erreur. Réponse immédiate 202 : le job s'exécute en arrière-plan ; le suivre par l'URL de "
                    + "l'en-tête Location. Tout ou rien : à la moindre erreur (fichier, valeur, référence, doublon), rien n'est "
                    + "écrit, et les erreurs sont consultables par GET /api/imports/{id}/erreurs. Un seul import à la fois.")
    @SecurityRequirement(name = OpenApiConfig.BEARER_SECURITY_SCHEME)
    @ApiResponse(responseCode = "202", description = "Import créé (EN_ATTENTE) et lancé en arrière-plan",
            headers = @Header(name = "Location", description = "URL de suivi de l'import : /api/imports/{id}"),
            content = @Content(schema = @Schema(implementation = ImportJobDTO.class)))
    @ApiResponse(responseCode = "400", description = "Aucun fichier envoyé, ou fichier illisible",
            content = @Content(mediaType = "text/plain", schema = @Schema(implementation = String.class)))
    @ApiResponse(responseCode = "403", description = "Jeton absent ou niveau 1 requis", content = @Content)
    @ApiResponse(responseCode = "409", description = "Un import est déjà en attente ou en cours",
            content = @Content(mediaType = "text/plain", schema = @Schema(implementation = String.class)))
    @ApiResponse(responseCode = "413", description = "Envoi trop volumineux : plus de 2 Mo pour un fichier ou de 25 Mo au total",
            content = @Content(mediaType = "text/plain", schema = @Schema(implementation = String.class)))
    public ResponseEntity<?> lancer(@Parameter(description = "Fichiers CSV à importer, un par table")
                                    @RequestParam(value = "fichiers", required = false) List<MultipartFile> fichiers,
                                    @Parameter(description = "Vrai pour seulement contrôler les fichiers, sans rien écrire")
                                    @RequestParam(value = "simulation", defaultValue = "false") boolean simulation,
                                    @Parameter(hidden = true) @AuthenticationPrincipal UtilisateurConnecte utilisateur) {
        ImportJobDTO job;
        try {
            job = importService.lancer(fichiers, simulation, utilisateur.getUsername());
        } catch (ImportCsvException e) {
            return ResponseEntity.status(e.getStatut()).contentType(TEXTE).body(e.getMessage());
        }
        URI suivi = ServletUriComponentsBuilder.fromCurrentRequest().path("/{id}").buildAndExpand(job.getId()).toUri();
        return ResponseEntity.status(202).location(suivi).body(job);
    }

    @GetMapping
    @LevelRequired(1)
    @Operation(summary = "Lister les imports",
            description = "Réservé au niveau 1 (Évêque). Historique des imports, simulations comprises, du plus récent au plus "
                    + "ancien (date de création, puis identifiant), avec leurs fichiers. Pagination : page à partir de 0, taille "
                    + "20 par défaut et 100 au plus (une taille supérieure est ramenée à 100). Les paramètres inconnus sont ignorés.")
    @SecurityRequirement(name = OpenApiConfig.BEARER_SECURITY_SCHEME)
    @ApiResponse(responseCode = "200", description = "Page de l'historique",
            content = @Content(schema = @Schema(implementation = PageDTO.class)))
    @ApiResponse(responseCode = "400", description = "Page négative, taille inférieure à 1 ou statut inconnu",
            content = @Content(mediaType = "text/plain", schema = @Schema(implementation = String.class)))
    @ApiResponse(responseCode = "403", description = "Jeton absent ou niveau 1 requis", content = @Content)
    public ResponseEntity<?> lister(@Parameter(description = DESCRIPTION_PAGE)
                                    @RequestParam(value = "page", defaultValue = "0") int page,
                                    @Parameter(description = DESCRIPTION_TAILLE)
                                    @RequestParam(value = "taille", defaultValue = "20") int taille,
                                    @Parameter(description = "Filtre facultatif : EN_ATTENTE, EN_COURS, REUSSI ou ECHOUE")
                                    @RequestParam(value = "statut", required = false) String statut) {
        String invalide = paginationInvalide(page, taille);
        if (invalide != null) {
            return ResponseEntity.badRequest().contentType(TEXTE).body(invalide);
        }
        StatutImport filtre = null;
        if (statut != null && !statut.isBlank()) {
            try {
                filtre = StatutImport.valueOf(statut.strip().toUpperCase(Locale.ROOT));
            } catch (IllegalArgumentException e) {
                return ResponseEntity.badRequest().contentType(TEXTE).body("Statut inconnu : " + statut + " (attendu : "
                        + Arrays.stream(StatutImport.values()).map(Enum::name).collect(Collectors.joining(", ")) + ")");
            }
        }
        return ResponseEntity.ok(importService.lister(page, taille, filtre));
    }

    @GetMapping("/{id}")
    @LevelRequired(1)
    @Operation(summary = "Consulter un import",
            description = "Réservé au niveau 1 (Évêque). Statut (EN_ATTENTE, EN_COURS, REUSSI ou ECHOUE), auteur, dates, "
                    + "compteurs, bilan et fichiers reçus avec la table détectée. Tant que l'import n'est pas terminé, l'en-tête "
                    + "Retry-After indique dans combien de secondes le consulter à nouveau. Un import terminé en échec répond "
                    + "aussi 200 : ses erreurs se consultent par GET /api/imports/{id}/erreurs.")
    @SecurityRequirement(name = OpenApiConfig.BEARER_SECURITY_SCHEME)
    @ApiResponse(responseCode = "200", description = "Import trouvé",
            headers = @Header(name = "Retry-After", description = "Secondes avant la prochaine consultation, si l'import n'est pas terminé"),
            content = @Content(schema = @Schema(implementation = ImportJobDTO.class)))
    @ApiResponse(responseCode = "403", description = "Jeton absent ou niveau 1 requis", content = @Content)
    @ApiResponse(responseCode = "404", description = "Import introuvable", content = @Content)
    public ResponseEntity<?> consulter(@Parameter(description = DESCRIPTION_ID) @PathVariable Integer id) {
        return importService.trouver(id)
                .<ResponseEntity<?>>map(job -> job.getStatut().estActif()
                        ? ResponseEntity.ok().header("Retry-After", RETRY_AFTER_SECONDES).body(job)
                        : ResponseEntity.ok(job))
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/{id}/erreurs")
    @LevelRequired(1)
    @Operation(summary = "Lister les erreurs d'un import",
            description = "Réservé au niveau 1 (Évêque). Une erreur par fichier, colonne et description, avec les lignes "
                    + "concernées en plages (en-tête = ligne 1) et leur nombre ; colonne et lignes sont vides pour une erreur "
                    + "sur le fichier entier. La valeur fautive n'est jamais reprise. Triées par fichier, puis par première "
                    + "ligne. Pagination : page à partir de 0, taille 20 par défaut et 100 au plus.")
    @SecurityRequirement(name = OpenApiConfig.BEARER_SECURITY_SCHEME)
    @ApiResponse(responseCode = "200", description = "Page des erreurs (vide si l'import n'en a pas)",
            content = @Content(schema = @Schema(implementation = PageDTO.class)))
    @ApiResponse(responseCode = "400", description = "Page négative ou taille inférieure à 1",
            content = @Content(mediaType = "text/plain", schema = @Schema(implementation = String.class)))
    @ApiResponse(responseCode = "403", description = "Jeton absent ou niveau 1 requis", content = @Content)
    @ApiResponse(responseCode = "404", description = "Import introuvable", content = @Content)
    public ResponseEntity<?> erreurs(@Parameter(description = DESCRIPTION_ID) @PathVariable Integer id,
                                     @Parameter(description = DESCRIPTION_PAGE)
                                     @RequestParam(value = "page", defaultValue = "0") int page,
                                     @Parameter(description = DESCRIPTION_TAILLE)
                                     @RequestParam(value = "taille", defaultValue = "20") int taille) {
        String invalide = paginationInvalide(page, taille);
        if (invalide != null) {
            return ResponseEntity.badRequest().contentType(TEXTE).body(invalide);
        }
        return importService.erreurs(id, page, taille)
                .<ResponseEntity<?>>map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    /** Motif du refus d'une pagination, ou null si elle est valide. */
    private static String paginationInvalide(int page, int taille) {
        if (page < 0) {
            return "Page invalide : " + page + " (attendu : 0 ou plus)";
        }
        if (taille < 1) {
            return "Taille de page invalide : " + taille + " (attendu : de 1 à " + ImportService.TAILLE_MAX + ")";
        }
        return null;
    }
}
