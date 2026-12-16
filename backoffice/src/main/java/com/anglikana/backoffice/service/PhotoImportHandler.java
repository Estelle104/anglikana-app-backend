package com.anglikana.backoffice.service;

import com.anglikana.backoffice.entity.Photo;
import com.anglikana.backoffice.repository.PhotoRepository;

import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Import de la table {@code photo}. Colonnes : id (facultatif), url (obligatoire, http ou https,
 * 255 caractères), description (255), date_ajout (facultative, aaaa-mm-jj, pas dans le futur ; date du
 * jour si vide), type_entite (obligatoire : eglise, ressource ou clerge), entite_id (obligatoire).
 *
 * <p>{@code entite_id} désigne une ligne de la table donnée par {@code type_entite}, résolue comme
 * toute référence (dans le lot si le fichier de cette table est envoyé, sinon en base). Doublon : même
 * entité, même url.</p>
 */
@Service
public class PhotoImportHandler extends ImportTableHandler<Photo> {

    static final Map<String, TableImport> TABLES_PAR_TYPE = Map.of(
            "eglise", TableImport.EGLISE,
            "ressource", TableImport.RESSOURCE,
            "clerge", TableImport.CLERGE);
    private static final List<String> TYPES = List.of("eglise", "ressource", "clerge");
    private static final String COLONNES_CLE = "type_entite, entite_id, url";

    private final PhotoRepository photoRepository;

    public PhotoImportHandler(PhotoRepository photoRepository) {
        this.photoRepository = photoRepository;
    }

    @Override
    public TableImport table() {
        return TableImport.PHOTO;
    }

    @Override
    protected Photo construire(ControleLigne controle) {
        Photo photo = Photo.builder()
                .url(controle.url("url", true, 255))
                .description(controle.texte("description", false, 255))
                .typeEntite(controle.parmi("type_entite", true, TYPES))
                .build();
        LocalDate date = controle.datePassee("date_ajout", false, ValeursImport.FORMAT_DATE_ISO, "aaaa-mm-jj");
        if (date != null) {
            photo.setDateAjout(date);
        }
        return photo;
    }

    /** entite_id : référence vers la table de type_entite. */
    @Override
    protected void completer(ControleLigne controle, LigneValidee<Photo> ligne) {
        Integer entite = controle.entierPositif("entite_id", true);
        String type = ligne.getEntite().getTypeEntite();
        if (entite != null && type != null) {
            ligne.ajouterReference("entite_id", TABLES_PAR_TYPE.get(type), entite);
        }
    }

    @Override
    protected List<CleDoublon> cles(LigneValidee<Photo> ligne) {
        Photo photo = ligne.getEntite();
        String entite = cleCible(ligne, "entite_id");
        if (entite == null || photo.getUrl() == null) {
            return List.of();
        }
        return List.of(cle(photo.getTypeEntite(), entite, photo.getUrl()));
    }

    @Override
    protected Set<CleDoublon> clesEnBase() {
        return photoRepository.findAll().stream()
                .map(photo -> cle(photo.getTypeEntite(), "B" + photo.getEntiteId(), photo.getUrl()))
                .collect(Collectors.toSet());
    }

    private static CleDoublon cle(String type, String entite, String url) {
        return new CleDoublon(COLONNES_CLE, type + "|" + entite + "|" + url);
    }

    @Override
    protected void lier(LigneValidee<Photo> ligne, LiaisonImport liaison) {
        ligne.getEntite().setEntiteId(liaison.id(ligne, "entite_id"));
    }
}
