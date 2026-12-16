package com.anglikana.backoffice.service;

import com.anglikana.backoffice.entity.Clerge;
import com.anglikana.backoffice.entity.Role;
import com.anglikana.backoffice.repository.ClergeRepository;
import com.anglikana.backoffice.repository.RoleRepository;
import com.anglikana.backoffice.service.LigneValidee.Cible;

import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Import de la table {@code clerge}. Règles reprises de l'import du clergé seul (sprint 4) :
 *
 * <ul>
 *   <li>id : obligatoire (référencé par les responsables) ;</li>
 *   <li>nom : obligatoire, 100 caractères ; prenom : facultatif, 100 caractères ;</li>
 *   <li>date_naissance : facultative, jj/mm/aaaa, pas dans le futur ;</li>
 *   <li>hierarchie : obligatoire, égale au nom du rôle désigné par role_id (comparée sans accents ni
 *       casse), enregistrée sous la forme de ce nom ;</li>
 *   <li>telephone : facultatif, mobile malgache, enregistré en +261 3X XX XXX XX ;</li>
 *   <li>email : facultatif, nom@domaine.tld, 150 caractères, en minuscules ;</li>
 *   <li>role_id : obligatoire, rôle du lot ou de la base.</li>
 * </ul>
 *
 * <p>Doublon (dans le fichier ou parmi les membres actifs en base) : même nom et prénom, même
 * téléphone ou même e-mail.</p>
 */
@Service
public class ClergeImportHandler extends ImportTableHandler<Clerge> {

    static final String HIERARCHIE_DIFFERENTE = "Ne correspond pas au rôle désigné par role_id (attendu : le nom de ce rôle)";
    static final String NOM_PRENOM = "nom, prenom";

    private final ClergeRepository clergeRepository;
    private final RoleRepository roleRepository;

    public ClergeImportHandler(ClergeRepository clergeRepository,
                               RoleRepository roleRepository) {
        this.clergeRepository = clergeRepository;
        this.roleRepository = roleRepository;
    }

    @Override
    public TableImport table() {
        return TableImport.CLERGE;
    }

    @Override
    protected Clerge construire(ControleLigne controle) {
        return Clerge.builder()
                .nom(controle.texte("nom", true, 100))
                .prenom(controle.texte("prenom", false, 100))
                .dateNaissance(controle.datePassee("date_naissance", false, ValeursImport.FORMAT_DATE_FR, "jj/mm/aaaa"))
                .hierarchie(controle.texte("hierarchie", true, 100))
                .telephone(controle.telephone("telephone"))
                .email(controle.email("email", 150))
                .build();
    }

    /** hierarchie doit être le nom du rôle désigné ; elle prend alors la forme exacte de ce nom. */
    @Override
    protected void apresResolution(List<LigneValidee<Clerge>> lignes, CollecteurErreursImport erreurs) {
        Map<Integer, Role> rolesEnBase = null;
        for (LigneValidee<Clerge> ligne : lignes) {
            Cible cible = ligne.cible("role_id");
            String hierarchie = ligne.getEntite().getHierarchie();
            if (cible == null || hierarchie == null) {
                continue;
            }
            String nomDuRole;
            if (cible.ligne() != null) {
                nomDuRole = ((Role) cible.ligne().getEntite()).getNom();
            } else if (cible.idBase() != null) {
                if (rolesEnBase == null) {
                    rolesEnBase = roleRepository.findAll().stream()
                            .collect(Collectors.toMap(Role::getId, Function.identity()));
                }
                nomDuRole = rolesEnBase.get(cible.idBase()).getNom();
            } else {
                continue;
            }
            if (nomDuRole == null) {
                continue;
            }
            if (ValeursImport.cleComparaison(hierarchie).equals(ValeursImport.cleComparaison(nomDuRole))) {
                ligne.getEntite().setHierarchie(nomDuRole);
            } else {
                signaler(erreurs, ligne, "hierarchie", HIERARCHIE_DIFFERENTE);
            }
        }
    }

    @Override
    protected List<CleDoublon> cles(LigneValidee<Clerge> ligne) {
        return clesDe(ligne.getEntite());
    }

    @Override
    protected Set<CleDoublon> clesEnBase() {
        // Membres actifs uniquement : @SQLRestriction("etat = 1") exclut les membres supprimés.
        Set<CleDoublon> cles = new HashSet<>();
        clergeRepository.findAll().forEach(existant -> cles.addAll(clesDe(existant)));
        return cles;
    }

    private static List<CleDoublon> clesDe(Clerge clerge) {
        List<CleDoublon> cles = new ArrayList<>();
        if (clerge.getNom() != null) {
            cles.add(new CleDoublon(NOM_PRENOM, ValeursImport.cleComparaison(clerge.getNom()) + "|"
                    + ValeursImport.cleComparaison(clerge.getPrenom())));
        }
        String telephone = ValeursImport.chiffresTelephone(clerge.getTelephone());
        if (telephone != null) {
            cles.add(new CleDoublon("telephone", telephone));
        }
        String email = ValeursImport.normaliserTexte(clerge.getEmail());
        if (email != null) {
            cles.add(new CleDoublon("email", email.toLowerCase(Locale.ROOT)));
        }
        return cles;
    }

    @Override
    protected void lier(LigneValidee<Clerge> ligne, LiaisonImport liaison) {
        ligne.getEntite().setRole(liaison.entite(ligne, "role_id", Role.class));
    }
}
