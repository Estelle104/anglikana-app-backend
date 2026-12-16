package com.anglikana.backoffice.sprint4;

import com.anglikana.backoffice.config.MethodSecurityConfig;
import com.anglikana.backoffice.config.SecurityConfig;
import com.anglikana.backoffice.controller.ImportController;
import com.anglikana.backoffice.controller.ImportCsvExceptionHandler;
import com.anglikana.backoffice.dto.ImportErreurDTO;
import com.anglikana.backoffice.dto.ImportJobDTO;
import com.anglikana.backoffice.dto.PageDTO;
import com.anglikana.backoffice.entity.StatutImport;
import com.anglikana.backoffice.repository.PerimetreRepository;
import com.anglikana.backoffice.security.AutorisationService;
import com.anglikana.backoffice.security.WithUtilisateurConnecte;
import com.anglikana.backoffice.service.CustomUserDetailsService;
import com.anglikana.backoffice.service.ImportCsvException;
import com.anglikana.backoffice.service.ImportService;
import com.anglikana.backoffice.service.JwtService;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.multipart.MaxUploadSizeExceededException;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Optional;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.endsWith;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Sprint 4 : endpoint unique POST /api/imports et consultation de l'historique (codes HTTP documentés,
 * accès niveau 1, Location, Retry-After, pagination). Le service d'import est simulé.
 */
@WebMvcTest(controllers = ImportController.class)
@Import({SecurityConfig.class, MethodSecurityConfig.class, AutorisationService.class, ImportCsvExceptionHandler.class})
class ImportControllerTest {

    private static final String ROUTE = "/api/imports";

    @Autowired private MockMvc mockMvc;

    @MockitoBean private ImportService importService;
    @MockitoBean private PerimetreRepository perimetreRepository;
    @MockitoBean private JwtService jwtService;
    @MockitoBean private CustomUserDetailsService userDetailsService;

    private static MockMultipartFile fichier(String nom) {
        return new MockMultipartFile("fichiers", nom, "text/csv", "id,nom\n1,École\n".getBytes(StandardCharsets.UTF_8));
    }

    private static ImportJobDTO job(int id, StatutImport statut) {
        ImportJobDTO job = new ImportJobDTO();
        job.setId(id);
        job.setStatut(statut);
        job.setAuteur("responsable");
        job.setFichiers(List.of());
        return job;
    }

    // ------------------------------------------------------------------ POST /api/imports

    @Test
    @WithUtilisateurConnecte(niveau = 1)
    void lancementAccepteAvecLocationDeSuivi() throws Exception {
        when(importService.lancer(any(), eq(true), eq("responsable"))).thenReturn(job(42, StatutImport.EN_ATTENTE));

        mockMvc.perform(multipart(ROUTE).file(fichier("types.csv")).file(fichier("role.csv")).param("simulation", "true"))
                .andExpect(status().isAccepted())
                .andExpect(header().string("Location", endsWith("/api/imports/42")))
                .andExpect(jsonPath("$.id").value(42))
                .andExpect(jsonPath("$.statut").value("EN_ATTENTE"));
    }

    @Test
    @WithUtilisateurConnecte(niveau = 1)
    void aucunFichierRefuseEn400() throws Exception {
        when(importService.lancer(isNull(), anyBoolean(), anyString()))
                .thenThrow(new ImportCsvException(400, "Aucun fichier : envoyer un ou plusieurs fichiers CSV"));

        mockMvc.perform(multipart(ROUTE))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith("text/plain"))
                .andExpect(content().string(containsString("Aucun fichier")));
    }

    @Test
    @WithUtilisateurConnecte(niveau = 1)
    void importDejaActifRefuseEn409() throws Exception {
        when(importService.lancer(any(), anyBoolean(), anyString()))
                .thenThrow(new ImportCsvException(409, "Un import est déjà en attente ou en cours"));

        mockMvc.perform(multipart(ROUTE).file(fichier("role.csv")))
                .andExpect(status().isConflict())
                .andExpect(content().string(containsString("déjà en attente ou en cours")));
    }

    @Test
    @WithUtilisateurConnecte(niveau = 1)
    void envoiTropVolumineuxRefuseEn413() throws Exception {
        when(importService.lancer(any(), anyBoolean(), anyString())).thenThrow(new MaxUploadSizeExceededException(25));

        mockMvc.perform(multipart(ROUTE).file(fichier("role.csv")))
                .andExpect(status().isPayloadTooLarge())
                .andExpect(content().string(containsString("Envoi trop volumineux")));
    }

    @Test
    @WithUtilisateurConnecte(clergeId = 3, niveau = 3)
    void lancementRefuseHorsDuNiveauUn() throws Exception {
        mockMvc.perform(multipart(ROUTE).file(fichier("role.csv")))
                .andExpect(status().isForbidden());
        verify(importService, never()).lancer(any(), anyBoolean(), anyString());
    }

    @Test
    void lancementRefuseSansJeton() throws Exception {
        mockMvc.perform(multipart(ROUTE).file(fichier("role.csv")))
                .andExpect(status().isForbidden());
    }

    // ------------------------------------------------------------------ GET /api/imports/{id}

    @Test
    @WithUtilisateurConnecte(niveau = 1)
    void importEnCoursAvecRetryAfter() throws Exception {
        when(importService.trouver(42)).thenReturn(Optional.of(job(42, StatutImport.EN_COURS)));

        mockMvc.perform(get(ROUTE + "/42"))
                .andExpect(status().isOk())
                .andExpect(header().string("Retry-After", "2"))
                .andExpect(jsonPath("$.statut").value("EN_COURS"));
    }

    @Test
    @WithUtilisateurConnecte(niveau = 1)
    void importTermineEnEchecSansRetryAfter() throws Exception {
        when(importService.trouver(42)).thenReturn(Optional.of(job(42, StatutImport.ECHOUE)));

        mockMvc.perform(get(ROUTE + "/42"))
                .andExpect(status().isOk())
                .andExpect(header().doesNotExist("Retry-After"))
                .andExpect(jsonPath("$.statut").value("ECHOUE"));
    }

    @Test
    @WithUtilisateurConnecte(niveau = 1)
    void importIntrouvable() throws Exception {
        when(importService.trouver(9)).thenReturn(Optional.empty());

        mockMvc.perform(get(ROUTE + "/9")).andExpect(status().isNotFound());
    }

    @Test
    void consultationRefuseeSansJeton() throws Exception {
        mockMvc.perform(get(ROUTE + "/42")).andExpect(status().isForbidden());
    }

    // ------------------------------------------------------------------ Listes paginées

    @Test
    @WithUtilisateurConnecte(niveau = 1)
    void historiqueFiltreParStatutEtTailleTransmise() throws Exception {
        when(importService.lister(1, 500, StatutImport.REUSSI))
                .thenReturn(new PageDTO<>(List.of(job(7, StatutImport.REUSSI)), 1, 100, 101, 2));

        mockMvc.perform(get(ROUTE).param("page", "1").param("taille", "500").param("statut", "reussi"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.taille").value(100))
                .andExpect(jsonPath("$.elements[0].id").value(7));
    }

    @Test
    @WithUtilisateurConnecte(niveau = 1)
    void historiqueParametresInvalides() throws Exception {
        mockMvc.perform(get(ROUTE).param("statut", "termine"))
                .andExpect(status().isBadRequest())
                .andExpect(content().string(containsString("EN_ATTENTE, EN_COURS, REUSSI, ECHOUE")));
        mockMvc.perform(get(ROUTE).param("page", "-1")).andExpect(status().isBadRequest());
        mockMvc.perform(get(ROUTE).param("taille", "0")).andExpect(status().isBadRequest());
        verify(importService, never()).lister(anyInt(), anyInt(), any());
    }

    @Test
    @WithUtilisateurConnecte(niveau = 1)
    void erreursDUnImport() throws Exception {
        ImportErreurDTO erreur = new ImportErreurDTO();
        erreur.setNomFichier("clerge.csv");
        erreur.setColonne("role_id");
        erreur.setDescription("Doit être un entier strictement positif");
        erreur.setLignes("24,70");
        erreur.setOccurrences(2);
        when(importService.erreurs(42, 0, 20)).thenReturn(Optional.of(new PageDTO<>(List.of(erreur), 0, 20, 1, 1)));
        when(importService.erreurs(9, 0, 20)).thenReturn(Optional.empty());

        mockMvc.perform(get(ROUTE + "/42/erreurs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.elements[0].lignes").value("24,70"))
                .andExpect(jsonPath("$.elements[0].occurrences").value(2));
        mockMvc.perform(get(ROUTE + "/9/erreurs")).andExpect(status().isNotFound());
        mockMvc.perform(get(ROUTE + "/42/erreurs").param("page", "-1")).andExpect(status().isBadRequest());
    }

    @Test
    @WithUtilisateurConnecte(clergeId = 3, niveau = 2)
    void listesRefuseesHorsDuNiveauUn() throws Exception {
        mockMvc.perform(get(ROUTE)).andExpect(status().isForbidden());
        mockMvc.perform(get(ROUTE + "/42/erreurs")).andExpect(status().isForbidden());
    }
}
