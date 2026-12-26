package com.gestionscolaire.service;

import com.gestionscolaire.entity.Role;
import com.gestionscolaire.entity.Utilisateur;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Collection;
import java.util.List;

/**
 * Représente l'utilisateur authentifié tel que Spring Security le manipule.
 * Les rôles et l'état actif viennent uniquement de la base de données.
 */
public class ComptePrincipal implements UserDetails {

    private final Long id;
    private final String email;
    private final String motDePasse;
    private final String nom;
    private final String prenom;
    private final Role role;
    private final boolean actif;

    public ComptePrincipal(Utilisateur utilisateur) {
        this.id = utilisateur.getId();
        this.email = utilisateur.getEmail() != null ? utilisateur.getEmail() : "";
        this.motDePasse = utilisateur.getMotDePasse() != null ? utilisateur.getMotDePasse() : "";
        this.nom = utilisateur.getNom();
        this.prenom = utilisateur.getPrenom();
        this.role = utilisateur.getRole();
        this.actif = utilisateur.isActif();
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return List.of(new SimpleGrantedAuthority("ROLE_" + role.name()));
    }

    @Override
    public String getPassword() {
        return motDePasse;
    }

    @Override
    public String getUsername() {
        return email;
    }

    @Override
    public boolean isEnabled() {
        return actif;
    }

    public Long getId() {
        return id;
    }

    public String getEmail() {
        return email;
    }

    public String getNom() {
        return nom;
    }

    public String getPrenom() {
        return prenom;
    }

    public Role getRole() {
        return role;
    }

    public boolean isActif() {
        return actif;
    }
}
