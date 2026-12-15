package com.anglikana.backoffice.entity;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDateTime;

/** Une action d'import, simulation comprise : historique, statut et compteurs. */
@Entity
@Table(name = "import_job")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class ImportJob {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    @Builder.Default
    private StatutImport statut = StatutImport.EN_ATTENTE;

    /** Vrai : contrôles seuls, rien n'est écrit. */
    @Column(nullable = false)
    @Builder.Default
    private Boolean simulation = false;

    /** Auteur de l'import. */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "utilisateur_id")
    private Utilisateur utilisateur;

    @Column(name = "date_creation", nullable = false)
    @Builder.Default
    private LocalDateTime dateCreation = LocalDateTime.now();

    @Column(name = "date_debut")
    private LocalDateTime dateDebut;

    @Column(name = "date_fin")
    private LocalDateTime dateFin;

    @Column(name = "lignes_lues", nullable = false)
    @Builder.Default
    private Integer lignesLues = 0;

    @Column(name = "lignes_creees", nullable = false)
    @Builder.Default
    private Integer lignesCreees = 0;

    /** Une erreur par ligne et par règle non respectée. */
    @Column(name = "nombre_erreurs", nullable = false)
    @Builder.Default
    private Integer nombreErreurs = 0;

    /** Erreur technique, sans valeur des fichiers. */
    @Column(columnDefinition = "TEXT")
    private String message;
}
