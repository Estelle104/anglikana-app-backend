package com.anglikana.backoffice.service;

import com.anglikana.backoffice.entity.Clerge;
import com.anglikana.backoffice.entity.Eglise;
import com.anglikana.backoffice.entity.Paroisse;
import com.anglikana.backoffice.repository.EgliseRepository;

import org.springframework.stereotype.Service;

import java.util.List;

/**
 * Import de la table {@code eglise}. Colonnes : id (obligatoire), nom (obligatoire, 150 caractères,
 * unique dans une même paroisse), adresse (255), localisation (POINT(longitude latitude) WKT
 * facultatif, WGS 84), historique, paroisse_id (obligatoire), responsable_id (clergé, facultatif),
 * lien_facebook (adresse http ou https, 255).
 */
@Service
public class EgliseImportHandler extends NomParParentImportHandler<Eglise> {

    private final EgliseRepository egliseRepository;

    public EgliseImportHandler(EgliseRepository egliseRepository) {
        this.egliseRepository = egliseRepository;
    }

    @Override
    public TableImport table() {
        return TableImport.EGLISE;
    }

    @Override
    protected Eglise construire(ControleLigne controle) {
        return Eglise.builder()
                .nom(controle.texte("nom", true, 150))
                .adresse(controle.texte("adresse", false, 255))
                .localisation(controle.point("localisation"))
                .historique(controle.texte("historique", false, null))
                .lienFacebook(controle.url("lien_facebook", false, 255))
                .build();
    }

    @Override
    protected String colonneParent() {
        return "paroisse_id";
    }

    @Override
    protected List<Eglise> existants() {
        return egliseRepository.findAll();
    }

    @Override
    protected String nomDe(Eglise eglise) {
        return eglise.getNom();
    }

    @Override
    protected Integer idParentDe(Eglise eglise) {
        return eglise.getParoisse().getId();
    }

    @Override
    protected void lier(LigneValidee<Eglise> ligne, LiaisonImport liaison) {
        ligne.getEntite().setParoisse(liaison.entite(ligne, "paroisse_id", Paroisse.class));
        ligne.getEntite().setResponsable(liaison.entite(ligne, "responsable_id", Clerge.class));
    }
}
