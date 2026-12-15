package com.anglikana.backoffice.service;

import com.anglikana.backoffice.entity.Clerge;
import com.anglikana.backoffice.entity.District;
import com.anglikana.backoffice.entity.Region;
import com.anglikana.backoffice.repository.DistrictRepository;

import org.springframework.stereotype.Service;

import java.util.List;

/**
 * Import de la table {@code district}. Colonnes : id (obligatoire), nom (obligatoire, 150 caractères, unique
 * dans une même région), carte_qgis (POLYGON WKT facultatif, d'un seul tenant, WGS 84), region_id (obligatoire),
 * responsable_id (clergé, facultatif).
 */
@Service
public class DistrictImportHandler extends NomParParentImportHandler<District> {

    private final DistrictRepository districtRepository;

    public DistrictImportHandler(DistrictRepository districtRepository) {
        this.districtRepository = districtRepository;
    }

    @Override
    public TableImport table() {
        return TableImport.DISTRICT;
    }

    @Override
    protected District construire(ControleLigne controle) {
        return District.builder()
                .nom(controle.texte("nom", true, 150))
                .carteQgis(controle.polygone("carte_qgis"))
                .build();
    }

    @Override
    protected String colonneParent() {
        return "region_id";
    }

    @Override
    protected List<District> existants() {
        return districtRepository.findAll();
    }

    @Override
    protected String nomDe(District entite) {
        return entite.getNom();
    }

    @Override
    protected Integer idParentDe(District entite) {
        return entite.getRegion().getId();
    }

    @Override
    protected void lier(LigneValidee<District> ligne, LiaisonImport liaison) {
        ligne.getEntite().setRegion(liaison.entite(ligne, "region_id", Region.class));
        ligne.getEntite().setResponsable(liaison.entite(ligne, "responsable_id", Clerge.class));
    }
}
