package com.anglikana.backoffice.sprint4;

import com.anglikana.backoffice.config.MethodSecurityConfig;
import com.anglikana.backoffice.config.SecurityConfig;
import com.anglikana.backoffice.controller.ClergeController;
import com.anglikana.backoffice.entity.Role;
import com.anglikana.backoffice.repository.ClergeRepository;
import com.anglikana.backoffice.repository.PerimetreRepository;
import com.anglikana.backoffice.repository.RoleRepository;
import com.anglikana.backoffice.repository.VerrouImportRepository;
import com.anglikana.backoffice.security.AutorisationService;
import com.anglikana.backoffice.security.WithUtilisateurConnecte;
import com.anglikana.backoffice.service.ClergeImportService;
import com.anglikana.backoffice.service.CustomUserDetailsService;
import com.anglikana.backoffice.service.HierarchieService;
import com.anglikana.backoffice.service.JwtService;
import com.anglikana.backoffice.service.LecteurCsv;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.List;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Sprint 4 : endpoint POST /api/clerges/imports (codes HTTP, accès niveau 1, corps des réponses).
 * Le service d'import est réel ; la base est simulée.
 */
@WebMvcTest(controllers = ClergeController.class)
@Import({SecurityConfig.class, MethodSecurityConfig.class, AutorisationService.class, ClergeImportService.class})
class ClergeImportControllerTest {

    private static final String ROUTE = "/api/clerges/imports";
    private static final String EN_TETE = "id,nom,prenom,date_naissance,hierarchie,telephone,email,role_id";

    @Autowired private MockMvc mockMvc;

    @MockitoBean private ClergeRepository clergeRepository;
    @MockitoBean private RoleRepository roleRepository;
    @MockitoBean private VerrouImportRepository verrouImportRepository;
    @MockitoBean private HierarchieService hierarchieService;
    @MockitoBean private PerimetreRepository perimetreRepository;
    @MockitoBean private JwtService jwtService;
    @MockitoBean private CustomUserDetailsService userDetailsService;

    @BeforeEach
    void preparer() {
        when(roleRepository.findAll()).thenReturn(List.of(
                Role.builder().id(3).nom("Doyen").niveau(3).build(),
                Role.builder().id(6).nom("Diacre").niveau(6).build()));
        when(clergeRepository.findAll()).thenReturn(List.of());
        when(clergeRepository.saveAll(anyList())).thenAnswer(invocation -> invocation.getArgument(0));
    }

    private static MockMultipartFile fichier(String contenu) {
        return new MockMultipartFile("fichier", "clerge.csv", "text/csv", contenu.getBytes(StandardCharsets.UTF_8));
    }

    private static MockMultipartFile csv(String... lignes) {
        return fichier(EN_TETE + "\n" + String.join("\n", lignes));
    }

    @Test
    @WithUtilisateurConnecte(niveau = 1)
    void importReussiAuNiveau1() throws Exception {
        mockMvc.perform(multipart(ROUTE).file(csv("1,Rabe,Jean,,Doyen,034 12 345 67,,3", "2,Rakoto,Paul,,Diacre,,,6")))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.lignesLues").value(2))
                .andExpect(jsonPath("$.lignesCreees").value(2))
                .andExpect(jsonPath("$.simulation").value(false))
                .andExpect(jsonPath("$.nombreErreurs").value(0))
                .andExpect(jsonPath("$.erreurs").isEmpty());
        verify(clergeRepository).saveAll(anyList());
    }

    @Test
    @WithUtilisateurConnecte(niveau = 1)
    void simulationValideNEcritRien() throws Exception {
        mockMvc.perform(multipart(ROUTE).file(csv("1,Rabe,Jean,,Doyen,,,3")).param("simulation", "true"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.simulation").value(true))
                .andExpect(jsonPath("$.lignesCreees").value(0));
        verify(clergeRepository, never()).saveAll(anyList());
    }

    @Test
    @WithUtilisateurConnecte(niveau = 1)
    void ligneInvalideRepond422SansRienEcrire() throws Exception {
        mockMvc.perform(multipart(ROUTE).file(csv("1,Rabe,Jean,,Doyen,,rabe@exemple,3", "2,Rakoto,Paul,,Doyen,,,4")))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.lignesLues").value(2))
                .andExpect(jsonPath("$.lignesCreees").value(0))
                .andExpect(jsonPath("$.nombreErreurs").value(2))
                .andExpect(jsonPath("$.erreurs[0].colonne").value("email"))
                .andExpect(jsonPath("$.erreurs[0].lignes").value("2"))
                .andExpect(jsonPath("$.erreurs[1].colonne").value("role_id"))
                .andExpect(jsonPath("$.erreurs[1].lignes").value("3"));
        verify(clergeRepository, never()).saveAll(anyList());
    }

    @Test
    @WithUtilisateurConnecte(niveau = 1)
    void fichierAbsentRepond400EnTexte() throws Exception {
        mockMvc.perform(multipart(ROUTE).param("simulation", "false"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.TEXT_PLAIN))
                .andExpect(content().string(containsString("Fichier absent ou vide")));
    }

    @Test
    @WithUtilisateurConnecte(niveau = 1)
    void enTeteNonConformeRepond400EnTexte() throws Exception {
        mockMvc.perform(multipart(ROUTE).file(fichier("nom,prenom\nRabe,Jean")))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.TEXT_PLAIN))
                .andExpect(content().string(containsString("En-tête non conforme")));
    }

    @Test
    @WithUtilisateurConnecte(niveau = 1)
    void fichierDePlusDUnMegaOctetRepond413() throws Exception {
        byte[] contenu = new byte[(int) LecteurCsv.TAILLE_MAX_OCTETS + 1];
        Arrays.fill(contenu, (byte) 'a');

        mockMvc.perform(multipart(ROUTE).file(new MockMultipartFile("fichier", "clerge.csv", "text/csv", contenu)))
                .andExpect(status().isContentTooLarge())
                .andExpect(content().string(containsString("Fichier trop volumineux")));
    }

    @Test
    void refuseSansJeton() throws Exception {
        mockMvc.perform(multipart(ROUTE).file(csv("1,Rabe,Jean,,Doyen,,,3")))
                .andExpect(status().isForbidden());
        verify(clergeRepository, never()).saveAll(anyList());
    }

    @Test
    @WithUtilisateurConnecte(clergeId = 6, niveau = 2)
    void refuseHorsDuNiveau1() throws Exception {
        mockMvc.perform(multipart(ROUTE).file(csv("1,Rabe,Jean,,Doyen,,,3")))
                .andExpect(status().isForbidden());
        verify(clergeRepository, never()).saveAll(anyList());
    }
}
