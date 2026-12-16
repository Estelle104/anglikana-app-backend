package com.anglikana.backoffice.service;

import com.anglikana.backoffice.entity.Role;
import com.anglikana.backoffice.repository.RoleRepository;

import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Import de la table {@code role} (référentiel). Colonnes : id (obligatoire), nom (obligatoire,
 * 100 caractères), niveau (obligatoire, entier &gt;= 1 : 1 = le plus haut), description.
 *
 * <p>Un rôle de même niveau déjà en base est <b>réutilisé</b> (rien n'est créé), à condition de porter
 * le même nom ; sinon c'est une erreur. Un rôle de même nom en base avec un autre niveau est aussi une
 * erreur. Dans le fichier, le niveau et le nom sont uniques.</p>
 */
@Service
public class RoleImportHandler extends ImportTableHandler<Role> {

    static final String NIVEAU_D_UN_AUTRE_ROLE = "Niveau déjà attribué en base à un rôle d'un autre nom";
    static final String NOM_D_UN_AUTRE_NIVEAU = "Rôle de même nom déjà en base avec un autre niveau";

    private final RoleRepository roleRepository;

    public RoleImportHandler(RoleRepository roleRepository) {
        this.roleRepository = roleRepository;
    }

    @Override
    public TableImport table() {
        return TableImport.ROLE;
    }

    @Override
    protected Role construire(ControleLigne controle) {
        return Role.builder()
                .nom(controle.texte("nom", true, 100))
                .niveau(controle.entier("niveau", true, 1))
                .description(controle.texte("description", false, null))
                .build();
    }

    @Override
    protected List<CleDoublon> cles(LigneValidee<Role> ligne) {
        Role role = ligne.getEntite();
        List<CleDoublon> cles = new ArrayList<>();
        if (role.getNiveau() != null) {
            cles.add(new CleDoublon("niveau", String.valueOf(role.getNiveau())));
        }
        if (role.getNom() != null) {
            cles.add(new CleDoublon("nom", ValeursImport.cleComparaison(role.getNom())));
        }
        return cles;
    }

    @Override
    protected Set<CleDoublon> clesEnBase() {
        return Set.of();
    }

    @Override
    protected Integer existantAReutiliser(LigneValidee<Role> ligne, CollecteurErreursImport erreurs) {
        Role role = ligne.getEntite();
        List<Role> existants = roleRepository.findAll();
        Map<Integer, Role> parNiveau = existants.stream()
                .collect(Collectors.toMap(Role::getNiveau, Function.identity(), (a, b) -> a));
        String nom = ValeursImport.cleComparaison(role.getNom());

        Role memeNiveau = parNiveau.get(role.getNiveau());
        if (memeNiveau != null) {
            if (ValeursImport.cleComparaison(memeNiveau.getNom()).equals(nom)) {
                return memeNiveau.getId();
            }
            signaler(erreurs, ligne, "nom", NIVEAU_D_UN_AUTRE_ROLE);
            return null;
        }
        if (existants.stream().anyMatch(existant -> ValeursImport.cleComparaison(existant.getNom()).equals(nom))) {
            signaler(erreurs, ligne, "niveau", NOM_D_UN_AUTRE_NIVEAU);
        }
        return null;
    }

    @Override
    protected void lier(LigneValidee<Role> ligne, LiaisonImport liaison) {
        // Aucune relation.
    }
}
