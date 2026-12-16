package com.anglikana.backoffice.entity;

import jakarta.persistence.*;
import lombok.*;

/**
 * Une erreur d'import : une seule ligne par (fichier, colonne, description), quel que soit le nombre
 * de lignes du fichier concernées. La valeur fautive n'est jamais enregistrée.
 */
@Entity
@Table(name = "import_erreur")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class ImportErreur {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "job_id")
    private ImportJob job;

    @Column(name = "nom_fichier", nullable = false, length = 255)
    private String nomFichier;

    @Column(name = "table_cible", length = 50)
    private String tableCible;

    /** Colonne concernée ; null pour une erreur sur toute la ligne ou tout le fichier. */
    @Column(length = 100)
    private String colonne;

    /** Règle non respectée, jamais la valeur fautive. */
    @Column(nullable = false, length = 500)
    private String description;

    /** Lignes du fichier en plages (en-tête = 1) : "2-4,9" ; null pour une erreur sur tout le fichier. */
    @Column(columnDefinition = "TEXT")
    private String lignes;

    @Column(nullable = false)
    private Integer occurrences;
}
