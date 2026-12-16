package com.anglikana.backoffice.service;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Traitement d'une table dont la clé métier est le nom, unique sous un même parent : diocèse (sans
 * parent), région, district, paroisse, église, ressource. Deux lignes de même nom (comparé sans
 * accents ni casse) sous le même parent sont des doublons, dans le fichier comme en base. Un parent
 * facultatif laissé vide (ressource sans église) compte comme un même parent « aucun ».
 *
 * @param <E> entité créée par chaque ligne
 */
public abstract class NomParParentImportHandler<E> extends ImportTableHandler<E> {

    /** Clé du parent d'une ligne dont le parent facultatif est vide. */
    static final String SANS_PARENT = "AUCUN";

    /** Colonne qui désigne le parent ; null pour une table sans parent (diocèse). */
    protected abstract String colonneParent();

    /** Lignes actives en base. */
    protected abstract List<E> existants();

    protected abstract String nomDe(E entite);

    /** Id du parent d'une ligne en base (sans charger le parent) ; null si elle n'en a pas. */
    protected abstract Integer idParentDe(E entite);

    @Override
    protected List<CleDoublon> cles(LigneValidee<E> ligne) {
        String nom = nomDe(ligne.getEntite());
        if (nom == null) {
            return List.of();
        }
        if (colonneParent() == null) {
            return List.of(new CleDoublon("nom", ValeursImport.cleComparaison(nom)));
        }
        if (!ligne.getReferences().containsKey(colonneParent())) {
            // Parent facultatif vide : parent « aucun ». Un parent obligatoire vide est déjà une
            // erreur de valeur, sans clé de doublon.
            return parentFacultatif() ? List.of(cle(nom, SANS_PARENT)) : List.of();
        }
        String parent = cleCible(ligne, colonneParent());
        return parent == null ? List.of() : List.of(cle(nom, parent));
    }

    @Override
    protected Set<CleDoublon> clesEnBase() {
        return existants().stream()
                .map(existant -> colonneParent() == null
                        ? new CleDoublon("nom", ValeursImport.cleComparaison(nomDe(existant)))
                        : cle(nomDe(existant), idParentDe(existant) == null ? SANS_PARENT : "B" + idParentDe(existant)))
                .collect(Collectors.toSet());
    }

    private boolean parentFacultatif() {
        return table().getReferences().stream()
                .anyMatch(reference -> reference.colonne().equals(colonneParent()) && !reference.obligatoire());
    }

    private CleDoublon cle(String nom, String parent) {
        return new CleDoublon("nom, " + colonneParent(), ValeursImport.cleComparaison(nom) + "|" + parent);
    }
}
