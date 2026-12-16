package com.anglikana.backoffice.security;

import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Collection;
import java.util.List;

/**
 * Utilisateur connecté, rechargé depuis la base à chaque requête par le filtre JWT.
 *
 * <p>Ses droits viennent de son clergé : le {@link #getNiveau() niveau} de son rôle
 * ({@link LevelRequired}) et les entités dont il est responsable ({@link NeedAuthorisation}).
 * Autorité unique : {@code NIVEAU_<n>} ({@link #SANS_NIVEAU} sans clergé ou sans rôle).</p>
 */
public class UtilisateurConnecte implements UserDetails {

    /**
     * Niveau d'un compte sans clergé ou dont le clergé n'a pas de rôle : le plus bas possible. Il ne
     * satisfait que {@link LevelRequired#TOUT_COMPTE}.
     */
    public static final int SANS_NIVEAU = Integer.MAX_VALUE;

    private final String nomUtilisateur;
    private final String motDePasse;
    private final boolean actif;
    private final Integer clergeId;
    private final int niveau;
    private final String roleNom;

    public UtilisateurConnecte(String nomUtilisateur, String motDePasse, boolean actif,
                               Integer clergeId, int niveau, String roleNom) {
        this.nomUtilisateur = nomUtilisateur;
        this.motDePasse = motDePasse;
        this.actif = actif;
        this.clergeId = clergeId;
        this.niveau = niveau;
        this.roleNom = roleNom;
    }

    /** Clergé lié au compte ; null si le compte n'en a pas. */
    public Integer getClergeId() { return clergeId; }

    /**
     * Niveau du rôle du clergé : 1 = Évêque (le plus haut), 2 = Archidiacre, 3 = Doyen,
     * 4 = Presbytère, 5 = Katekista, 6 = Diacre ; {@link #SANS_NIVEAU} sans rôle.
     */
    public int getNiveau() { return niveau; }

    /** Niveau à exposer dans les réponses (connexion, profil) : null sans rôle. */
    public Integer getNiveauRole() { return niveau == SANS_NIVEAU ? null : niveau; }

    /** Nom du rôle (« Évêque »...) ; null sans rôle. */
    public String getRoleNom() { return roleNom; }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return List.of(new SimpleGrantedAuthority("NIVEAU_" + niveau));
    }

    @Override
    public String getPassword() { return motDePasse; }

    @Override
    public String getUsername() { return nomUtilisateur; }

    @Override
    public boolean isEnabled() { return actif; }
}
