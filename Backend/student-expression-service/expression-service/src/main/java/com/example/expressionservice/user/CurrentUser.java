package com.example.expressionservice.user;

import org.springframework.cloud.client.ServiceInstance;
import org.springframework.cloud.client.loadbalancer.LoadBalancerClient;
import org.springframework.http.HttpHeaders;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

/** Identite de l'appelant : User Management donne l'id numerique a partir de son propre jeton. */
@Component
public class CurrentUser {

    private final LoadBalancerClient loadBalancer;

    public CurrentUser(LoadBalancerClient loadBalancer) {
        this.loadBalancer = loadBalancer;
    }

    public Long id() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (!(authentication instanceof JwtAuthenticationToken token)) {
            throw new AccessDeniedException("Jeton manquant");
        }
        ServiceInstance instance = loadBalancer.choose("user-management-service");
        if (instance == null) {
            throw new RestClientException("User Management indisponible");
        }
        Me me = RestClient.create()
                .get()
                .uri(instance.getUri() + "/api/users/me")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token.getToken().getTokenValue())
                .retrieve()
                .body(Me.class);
        if (me == null || me.id() == null) {
            throw new AccessDeniedException("Profil introuvable");
        }
        return me.id();
    }

    /** Pour l'affichage seulement : null si l'identite ne peut pas etre lue. */
    public Long idOrNull() {
        try {
            return id();
        } catch (AccessDeniedException | RestClientException exception) {
            return null;
        }
    }

    public void requireSelf(Integer userId) {
        if (userId == null || id() != userId.longValue()) {
            throw new AccessDeniedException("Action reservee a l'auteur");
        }
    }

    public void requireOwnerOrAdmin(Integer ownerId) {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        boolean admin = authentication != null && authentication.getAuthorities().stream()
                .anyMatch(authority -> "ROLE_ADMIN".equals(authority.getAuthority()));
        if (!admin) {
            requireSelf(ownerId);
        }
    }

    private record Me(Long id) {
    }
}
