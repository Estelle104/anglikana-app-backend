package com.anglikana.backoffice.service;

import com.anglikana.backoffice.entity.Clerge;
import com.anglikana.backoffice.entity.Diocese;
import com.anglikana.backoffice.repository.DioceseRepository;

import org.springframework.stereotype.Service;

import java.util.List;

/**
 * Import de la table {@code diocese}. Colonnes : id (obligatoire), nom (obligatoire, 150 caractères,
 * unique), carte_qgis (POLYGON WKT facultatif, d'un seul tenant, WGS 84), presentation, coordonnees
 * (100 caractères), responsable_id (clergé, facultatif).
 */
@Service
public class DioceseImportHandler extends NomParParentImportHandler<Diocese> {

    private final DioceseRepository dioceseRepository;

    public DioceseImportHandler(DioceseRepository dioceseRepository) {
        this.dioceseRepository = dioceseRepository;
    }

    @Override
    public TableImport table() {
        return TableImport.DIOCESE;
    }

    @Override
    protected Diocese construire(ControleLigne controle) {
        return Diocese.builder()
                .nom(controle.texte("nom", true, 150))
                .carteQgis(controle.polygone("carte_qgis"))
                .presentation(controle.texte("presentation", false, null))
                .coordonnees(controle.texte("coordonnees", false, 100))
                .build();
    }

    @Override
    protected String colonneParent() {
        return null;
    }

    @Override
    protected List<Diocese> existants() {
        return dioceseRepository.findAll();
    }

    @Override
    protected String nomDe(Diocese diocese) {
        return diocese.getNom();
    }

    @Override
    protected Integer idParentDe(Diocese diocese) {
        return null;
    }

    @Override
    protected void lier(LigneValidee<Diocese> ligne, LiaisonImport liaison) {
        ligne.getEntite().setResponsable(liaison.entite(ligne, "responsable_id", Clerge.class));
    }
}
