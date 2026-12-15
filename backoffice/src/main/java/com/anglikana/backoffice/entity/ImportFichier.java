package com.anglikana.backoffice.entity;

import jakarta.persistence.*;
import lombok.*;

/** Un fichier reçu par un import, et la table détectée par son en-tête. */
@Entity
@Table(name = "import_fichier")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class ImportFichier {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "job_id")
    private ImportJob job;

    @Column(name = "nom_fichier", nullable = false, length = 255)
    private String nomFichier;

    /** Nom de la table détectée ; null si l'en-tête n'est reconnu par aucune table. */
    @Column(name = "table_cible", length = 50)
    private String tableCible;

    /** Ordre de traitement de la table (1 = role ... 11 = photo) ; null si la table est inconnue. */
    private Integer ordre;

    @Column(name = "lignes_lues", nullable = false)
    @Builder.Default
    private Integer lignesLues = 0;

    @Column(name = "lignes_creees", nullable = false)
    @Builder.Default
    private Integer lignesCreees = 0;
}
