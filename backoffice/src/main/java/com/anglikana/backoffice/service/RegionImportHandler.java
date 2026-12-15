package com.anglikana.backoffice.service;

import com.anglikana.backoffice.entity.Clerge;
import com.anglikana.backoffice.entity.Diocese;
import com.anglikana.backoffice.entity.Region;
import com.anglikana.backoffice.repository.RegionRepository;

import org.springframework.stereotype.Service;

import java.util.List;

/**
 * Import de la table {@code region}. Colonnes : id (obligatoire), nom (obligatoire, 150 caractères, unique
 * dans un même diocèse), carte_qgis (POLYGON WKT facultatif, d'un seul tenant, WGS 84), diocese_id (obligatoire),
 * responsable_id (clergé, facultatif).
 */
@Service
public class RegionImportHandler extends NomParParentImportHandler<Region> {

    private final RegionRepository regionRepository;

    public RegionImportHandler(RegionRepository regionRepository) {
        this.regionRepository = regionRepository;
    }

    @Override
    public TableImport table() {
        return TableImport.REGION;
    }

    @Override
    protected Region construire(ControleLigne controle) {
        return Region.builder()
                .nom(controle.texte("nom", true, 150))
                .carteQgis(controle.polygone("carte_qgis"))
                .build();
    }

    @Override
    protected String colonneParent() {
        return "diocese_id";
    }

    @Override
    protected List<Region> existants() {
        return regionRepository.findAll();
    }

    @Override
    protected String nomDe(Region entite) {
        return entite.getNom();
    }

    @Override
    protected Integer idParentDe(Region entite) {
        return entite.getDiocese().getId();
    }

    @Override
    protected void lier(LigneValidee<Region> ligne, LiaisonImport liaison) {
        ligne.getEntite().setDiocese(liaison.entite(ligne, "diocese_id", Diocese.class));
        ligne.getEntite().setResponsable(liaison.entite(ligne, "responsable_id", Clerge.class));
    }
}
