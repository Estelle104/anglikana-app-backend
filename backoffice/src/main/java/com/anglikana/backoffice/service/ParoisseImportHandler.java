package com.anglikana.backoffice.service;

import com.anglikana.backoffice.entity.Clerge;
import com.anglikana.backoffice.entity.District;
import com.anglikana.backoffice.entity.Paroisse;
import com.anglikana.backoffice.repository.ParoisseRepository;

import org.springframework.stereotype.Service;

import java.util.List;

/**
 * Import de la table {@code paroisse}. Colonnes : id (obligatoire), nom (obligatoire, 150 caractères, unique
 * dans un même district), carte_qgis (POLYGON WKT facultatif, d'un seul tenant, WGS 84), district_id (obligatoire),
 * responsable_id (clergé, facultatif).
 */
@Service
public class ParoisseImportHandler extends NomParParentImportHandler<Paroisse> {

    private final ParoisseRepository paroisseRepository;

    public ParoisseImportHandler(ParoisseRepository paroisseRepository) {
        this.paroisseRepository = paroisseRepository;
    }

    @Override
    public TableImport table() {
        return TableImport.PAROISSE;
    }

    @Override
    protected Paroisse construire(ControleLigne controle) {
        return Paroisse.builder()
                .nom(controle.texte("nom", true, 150))
                .carteQgis(controle.polygone("carte_qgis"))
                .build();
    }

    @Override
    protected String colonneParent() {
        return "district_id";
    }

    @Override
    protected List<Paroisse> existants() {
        return paroisseRepository.findAll();
    }

    @Override
    protected String nomDe(Paroisse entite) {
        return entite.getNom();
    }

    @Override
    protected Integer idParentDe(Paroisse entite) {
        return entite.getDistrict().getId();
    }

    @Override
    protected void lier(LigneValidee<Paroisse> ligne, LiaisonImport liaison) {
        ligne.getEntite().setDistrict(liaison.entite(ligne, "district_id", District.class));
        ligne.getEntite().setResponsable(liaison.entite(ligne, "responsable_id", Clerge.class));
    }
}
