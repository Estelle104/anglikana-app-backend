package com.anglikana.backoffice.service;

import com.anglikana.backoffice.entity.Eglise;
import com.anglikana.backoffice.entity.HoraireCulte;
import com.anglikana.backoffice.repository.HoraireCulteRepository;

import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Import de la table {@code horaire_culte}. Colonnes : id (facultatif), jour (obligatoire, Lundi à
 * Dimanche, enregistré sous cette forme), libelle (150), debut (obligatoire, HH:mm ou HH:mm:ss), fin
 * (facultative, après debut), eglise_id (obligatoire).
 *
 * <p>Doublon : même église, même jour, même heure de début.</p>
 */
@Service
public class HoraireCulteImportHandler extends ImportTableHandler<HoraireCulte> {

    static final List<String> JOURS = List.of("Lundi", "Mardi", "Mercredi", "Jeudi", "Vendredi", "Samedi", "Dimanche");
    static final String FIN_AVANT_DEBUT = "L'heure de fin doit être après l'heure de début";
    private static final String COLONNES_CLE = "eglise_id, jour, debut";

    private final HoraireCulteRepository horaireCulteRepository;

    public HoraireCulteImportHandler(HoraireCulteRepository horaireCulteRepository) {
        this.horaireCulteRepository = horaireCulteRepository;
    }

    @Override
    public TableImport table() {
        return TableImport.HORAIRE_CULTE;
    }

    @Override
    protected HoraireCulte construire(ControleLigne controle) {
        return HoraireCulte.builder()
                .jour(controle.parmi("jour", true, JOURS))
                .libelle(controle.texte("libelle", false, 150))
                .debut(controle.heure("debut", true))
                .fin(controle.heure("fin", false))
                .build();
    }

    @Override
    protected void completer(ControleLigne controle, LigneValidee<HoraireCulte> ligne) {
        HoraireCulte horaire = ligne.getEntite();
        if (horaire.getDebut() != null && horaire.getFin() != null && !horaire.getFin().isAfter(horaire.getDebut())) {
            controle.erreur("fin", FIN_AVANT_DEBUT);
        }
    }

    @Override
    protected List<CleDoublon> cles(LigneValidee<HoraireCulte> ligne) {
        HoraireCulte horaire = ligne.getEntite();
        String eglise = cleCible(ligne, "eglise_id");
        if (eglise == null || horaire.getJour() == null || horaire.getDebut() == null) {
            return List.of();
        }
        return List.of(cle(eglise, horaire));
    }

    @Override
    protected Set<CleDoublon> clesEnBase() {
        return horaireCulteRepository.findAll().stream()
                .filter(horaire -> horaire.getJour() != null && horaire.getDebut() != null)
                .map(horaire -> cle("B" + horaire.getEglise().getId(), horaire))
                .collect(Collectors.toSet());
    }

    private static CleDoublon cle(String eglise, HoraireCulte horaire) {
        return new CleDoublon(COLONNES_CLE, eglise + "|" + ValeursImport.cleComparaison(horaire.getJour())
                + "|" + horaire.getDebut());
    }

    @Override
    protected void lier(LigneValidee<HoraireCulte> ligne, LiaisonImport liaison) {
        ligne.getEntite().setEglise(liaison.entite(ligne, "eglise_id", Eglise.class));
    }
}
