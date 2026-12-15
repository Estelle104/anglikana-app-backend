package com.anglikana.backoffice.service;

import com.anglikana.backoffice.entity.TypeRessource;
import com.anglikana.backoffice.repository.TypeRessourceRepository;

import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Set;

/**
 * Import de la table {@code type_ressource} (référentiel). Colonnes : id (obligatoire), nom
 * (obligatoire, 100 caractères, unique dans le fichier). Un type de même nom déjà en base (comparé sans
 * accents ni casse) est <b>réutilisé</b> : rien n'est créé.
 */
@Service
public class TypeRessourceImportHandler extends ImportTableHandler<TypeRessource> {

    private final TypeRessourceRepository typeRessourceRepository;

    public TypeRessourceImportHandler(TypeRessourceRepository typeRessourceRepository) {
        this.typeRessourceRepository = typeRessourceRepository;
    }

    @Override
    public TableImport table() {
        return TableImport.TYPE_RESSOURCE;
    }

    @Override
    protected TypeRessource construire(ControleLigne controle) {
        return TypeRessource.builder()
                .nom(controle.texte("nom", true, 100))
                .build();
    }

    @Override
    protected List<CleDoublon> cles(LigneValidee<TypeRessource> ligne) {
        String nom = ligne.getEntite().getNom();
        return nom == null ? List.of() : List.of(new CleDoublon("nom", ValeursImport.cleComparaison(nom)));
    }

    @Override
    protected Set<CleDoublon> clesEnBase() {
        return Set.of();
    }

    @Override
    protected Integer existantAReutiliser(LigneValidee<TypeRessource> ligne, CollecteurErreursImport erreurs) {
        String nom = ValeursImport.cleComparaison(ligne.getEntite().getNom());
        return typeRessourceRepository.findAll().stream()
                .filter(existant -> ValeursImport.cleComparaison(existant.getNom()).equals(nom))
                .map(TypeRessource::getId)
                .findFirst()
                .orElse(null);
    }

    @Override
    protected void lier(LigneValidee<TypeRessource> ligne, LiaisonImport liaison) {
        // Aucune relation.
    }
}
