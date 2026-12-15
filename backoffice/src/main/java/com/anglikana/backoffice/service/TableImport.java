package com.anglikana.backoffice.service;

import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * Tables alimentées par l'import généralisé, dans leur <b>ordre de traitement</b> : une table n'est
 * traitée qu'après les tables qu'elle référence (role et type_ressource, puis le clergé, la chaîne
 * Diocèse → Église, enfin ressources, horaires et photos).
 *
 * <p>La table d'un fichier est <b>détectée par son en-tête</b> : l'ensemble de ses colonnes (ordre
 * libre) doit être exactement celui d'une table. Les ensembles sont tous distincts. Le nom du fichier
 * ne sert qu'aux messages.</p>
 *
 * <p>Identifiants : la colonne {@code id} d'un fichier ne sert qu'à relier les fichiers d'un même
 * import, la base génère les siens. Elle est obligatoire et unique pour les tables référencées par
 * d'autres, facultative pour les tables feuilles (ressource, horaire_culte, photo).</p>
 *
 * <p>Les tables référentielles (role, type_ressource) réutilisent une ligne déjà en base de même clé
 * métier au lieu de la créer.</p>
 *
 * <p>La référence de {@code photo.entite_id} dépend de {@code type_entite} (eglise, ressource ou
 * clerge) : elle n'est pas déclarée ici mais contrôlée par le traitement des photos.</p>
 */
public enum TableImport {

    ROLE("role", true, true,
            List.of("id", "nom", "niveau", "description"),
            List.of()),
    TYPE_RESSOURCE("type_ressource", true, true,
            List.of("id", "nom"),
            List.of()),
    CLERGE("clerge", true, false,
            List.of("id", "nom", "prenom", "date_naissance", "hierarchie", "telephone", "email", "role_id"),
            List.of(new Reference("role_id", ROLE, true))),
    DIOCESE("diocese", true, false,
            List.of("id", "nom", "carte_qgis", "presentation", "coordonnees", "responsable_id"),
            List.of(new Reference("responsable_id", CLERGE, false))),
    REGION("region", true, false,
            List.of("id", "nom", "carte_qgis", "diocese_id", "responsable_id"),
            List.of(new Reference("diocese_id", DIOCESE, true), new Reference("responsable_id", CLERGE, false))),
    DISTRICT("district", true, false,
            List.of("id", "nom", "carte_qgis", "region_id", "responsable_id"),
            List.of(new Reference("region_id", REGION, true), new Reference("responsable_id", CLERGE, false))),
    PAROISSE("paroisse", true, false,
            List.of("id", "nom", "carte_qgis", "district_id", "responsable_id"),
            List.of(new Reference("district_id", DISTRICT, true), new Reference("responsable_id", CLERGE, false))),
    EGLISE("eglise", true, false,
            List.of("id", "nom", "adresse", "localisation", "historique", "paroisse_id", "responsable_id",
                    "lien_facebook"),
            List.of(new Reference("paroisse_id", PAROISSE, true), new Reference("responsable_id", CLERGE, false))),
    RESSOURCE("ressource", false, false,
            List.of("id", "nom", "adresse", "localisation", "type_id", "eglise_id", "responsable_id"),
            List.of(new Reference("type_id", TYPE_RESSOURCE, false), new Reference("eglise_id", EGLISE, false),
                    new Reference("responsable_id", CLERGE, false))),
    HORAIRE_CULTE("horaire_culte", false, false,
            List.of("id", "jour", "libelle", "debut", "fin", "eglise_id"),
            List.of(new Reference("eglise_id", EGLISE, true))),
    PHOTO("photo", false, false,
            List.of("id", "url", "description", "date_ajout", "type_entite", "entite_id"),
            List.of());

    private final String nom;
    private final boolean idObligatoire;
    private final boolean referentiel;
    private final List<String> colonnes;
    private final List<Reference> references;

    TableImport(String nom, boolean idObligatoire, boolean referentiel, List<String> colonnes,
                List<Reference> references) {
        this.nom = nom;
        this.idObligatoire = idObligatoire;
        this.referentiel = referentiel;
        this.colonnes = colonnes;
        this.references = references;
    }

    /** Nom de la table en base (« eglise »), enregistré dans {@code import_fichier.table_cible}. */
    public String getNom() { return nom; }

    /** Ordre de traitement : 1 (role) à 11 (photo). */
    public int getOrdre() { return ordinal() + 1; }

    /** Vrai si la colonne id doit être remplie (table référencée par d'autres). */
    public boolean isIdObligatoire() { return idObligatoire; }

    /** Vrai pour role et type_ressource : une ligne de même clé métier en base est réutilisée. */
    public boolean isReferentiel() { return referentiel; }

    /** Colonnes attendues dans l'en-tête, dans l'ordre des fichiers de référence. */
    public List<String> getColonnes() { return colonnes; }

    /** Colonnes qui désignent une ligne d'une table traitée avant celle-ci. */
    public List<Reference> getReferences() { return references; }

    /** Tables dans leur ordre de traitement. */
    public static List<TableImport> dansLOrdre() {
        return List.of(values());
    }

    /**
     * Table dont l'ensemble des colonnes est exactement celui de l'en-tête (ordre libre). L'en-tête ne
     * doit pas contenir de colonne répétée : c'est au lecteur de le refuser avant.
     */
    public static Optional<TableImport> detecter(Collection<String> enTete) {
        Set<String> colonnesFichier = new LinkedHashSet<>(enTete);
        for (TableImport table : values()) {
            if (table.colonnes.size() == colonnesFichier.size() && colonnesFichier.containsAll(table.colonnes)) {
                return Optional.of(table);
            }
        }
        return Optional.empty();
    }

    /**
     * Table la plus proche d'un en-tête non reconnu : celle qui partage le plus de colonnes avec lui
     * (la première dans l'ordre en cas d'égalité) ; vide si aucune colonne n'est commune.
     */
    public static Optional<TableImport> plusProche(Collection<String> enTete) {
        return dansLOrdre().stream()
                .filter(table -> communes(table, enTete) > 0)
                .max(Comparator.comparingLong((TableImport table) -> communes(table, enTete))
                        .thenComparing(Comparator.comparingInt(TableImport::getOrdre).reversed()));
    }

    private static long communes(TableImport table, Collection<String> enTete) {
        return enTete.stream().distinct().filter(table.colonnes::contains).count();
    }

    /**
     * Colonne d'une table qui désigne une ligne d'une autre table (sa table parente).
     *
     * @param obligatoire vrai si la colonne doit être remplie (clé étrangère NOT NULL, ou rôle du
     *                    clergé) ; le responsable est toujours facultatif
     */
    public record Reference(String colonne, TableImport table, boolean obligatoire) {
    }
}
