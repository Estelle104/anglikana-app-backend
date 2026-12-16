package com.anglikana.backoffice.dto;

public class LoginResponse {

    private String token;
    private String nomUtilisateur;
    private String role;
    /** Niveau du rôle : 1 = Évêque (le plus haut), 2 = Archidiacre, 3 = Doyen, 4 = Presbytère, 5 = Katekista, 6 = Diacre ; null sans rôle. */
    private Integer niveau;

    public LoginResponse() {
    }

    public LoginResponse(String token, String nomUtilisateur, String role, Integer niveau) {
        this.token = token;
        this.nomUtilisateur = nomUtilisateur;
        this.role = role;
        this.niveau = niveau;
    }

    public String getToken() {
        return token;
    }

    public void setToken(String token) {
        this.token = token;
    }

    public String getNomUtilisateur() {
        return nomUtilisateur;
    }

    public void setNomUtilisateur(String nomUtilisateur) {
        this.nomUtilisateur = nomUtilisateur;
    }

    public String getRole() {
        return role;
    }

    public void setRole(String role) {
        this.role = role;
    }

    public Integer getNiveau() {
        return niveau;
    }

    public void setNiveau(Integer niveau) {
        this.niveau = niveau;
    }
}
