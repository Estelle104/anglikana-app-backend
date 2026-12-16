package com.anglikana.backoffice.service;

import com.anglikana.backoffice.entity.Clerge;
import com.anglikana.backoffice.entity.Eglise;
import com.anglikana.backoffice.entity.Ressource;
import com.anglikana.backoffice.entity.TypeRessource;
import com.anglikana.backoffice.repository.RessourceRepository;

import org.springframework.stereotype.Service;

import java.util.List;

/**
 * Import de la table {@code ressource}. Colonnes : id (facultatif : seule une photo peut viser une
 * ressource par son id), nom (obligatoire, 150 caractères, unique dans une même église, ou parmi les
 * ressources sans église), adresse (255), localisation (POINT WKT facultatif, WGS 84), type_id
 * (facultatif depuis V6), eglise_id (facultatif depuis V6), responsable_id (clergé, facultatif).
 */
@Service
public class RessourceImportHandler extends NomParParentImportHandler<Ressource> {

    private final RessourceRepository ressourceRepository;

    public RessourceImportHandler(RessourceRepository ressourceRepository) {
        this.ressourceRepository = ressourceRepository;
    }

    @Override
    public TableImport table() {
        return TableImport.RESSOURCE;
    }

    @Override
    protected Ressource construire(ControleLigne controle) {
        return Ressource.builder()
                .nom(controle.texte("nom", true, 150))
                .adresse(controle.texte("adresse", false, 255))
                .localisation(controle.point("localisation"))
                .build();
    }

    @Override
    protected String colonneParent() {
        return "eglise_id";
    }

    @Override
    protected List<Ressource> existants() {
        return ressourceRepository.findAll();
    }

    @Override
    protected String nomDe(Ressource ressource) {
        return ressource.getNom();
    }

    @Override
    protected Integer idParentDe(Ressource ressource) {
        return ressource.getEglise() != null ? ressource.getEglise().getId() : null;
    }

    @Override
    protected void lier(LigneValidee<Ressource> ligne, LiaisonImport liaison) {
        ligne.getEntite().setType(liaison.entite(ligne, "type_id", TypeRessource.class));
        ligne.getEntite().setEglise(liaison.entite(ligne, "eglise_id", Eglise.class));
        ligne.getEntite().setResponsable(liaison.entite(ligne, "responsable_id", Clerge.class));
    }
}
