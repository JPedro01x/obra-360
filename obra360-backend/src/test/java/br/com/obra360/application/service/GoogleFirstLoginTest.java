package br.com.obra360.application.service;

import br.com.obra360.domain.entity.UsuarioEntity;
import br.com.obra360.application.model.IdentidadeGoogleVerificada;
import br.com.obra360.infrastructure.persistence.adapter.AutenticarGoogleJpaAdapter;
import jakarta.persistence.EntityManager;
import jakarta.persistence.TypedQuery;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.server.ResponseStatusException;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class GoogleFirstLoginTest {
    @Test
    @SuppressWarnings("unchecked")
    void signsInAndAutomaticallyBindsOneActiveAccountWithTheVerifiedGoogleEmail() {
        EntityManager em = mock(EntityManager.class);
        br.com.obra360.infrastructure.security.JwtService tokens = mock(br.com.obra360.infrastructure.security.JwtService.class);
        TypedQuery<UsuarioEntity> linked = mock(TypedQuery.class, RETURNS_SELF);
        TypedQuery<UsuarioEntity> candidates = mock(TypedQuery.class, RETURNS_SELF);
        when(em.createQuery(contains("u.googleSubject"), eq(UsuarioEntity.class))).thenReturn(linked);
        when(em.createQuery(contains("lower(u.email)"), eq(UsuarioEntity.class))).thenReturn(candidates);
        when(linked.getResultList()).thenReturn(List.of());
        var user = UsuarioEntity.builder().id(1L).empresaId(2L).email("admin@horizonte.com.br")
            .perfil("SUPER_ADMIN").ativo(true).googleLoginAutorizado(false).build();
        when(candidates.getResultList()).thenReturn(List.of(user));
        when(tokens.issue(user)).thenReturn("session");
        var adapter = new AutenticarGoogleJpaAdapter(em, tokens);

        assertEquals("session", adapter.autenticar(new IdentidadeGoogleVerificada("verified-google-subject", user.getEmail())));
        assertEquals("verified-google-subject", user.getGoogleSubject());
        assertFalse(user.isGoogleLoginAutorizado());
        assertEquals("SUPER_ADMIN", user.getPerfil());
        verify(tokens, times(1)).issue(user);
    }

    @Test
    @SuppressWarnings("unchecked")
    void rejectsWhenTheVerifiedGoogleEmailMatchesMoreThanOneAccount() {
        EntityManager em = mock(EntityManager.class);
        TypedQuery<UsuarioEntity> linked = mock(TypedQuery.class, RETURNS_SELF);
        TypedQuery<UsuarioEntity> candidates = mock(TypedQuery.class, RETURNS_SELF);
        when(em.createQuery(contains("u.googleSubject"), eq(UsuarioEntity.class))).thenReturn(linked);
        when(em.createQuery(contains("lower(u.email)"), eq(UsuarioEntity.class))).thenReturn(candidates);
        when(linked.getResultList()).thenReturn(List.of());
        when(candidates.getResultList()).thenReturn(List.of(
            UsuarioEntity.builder().id(1L).email("Admin@horizonte.com.br").ativo(true).build(),
            UsuarioEntity.builder().id(2L).email("admin@horizonte.com.br").ativo(true).build()));
        var adapter = new AutenticarGoogleJpaAdapter(em, mock(br.com.obra360.infrastructure.security.JwtService.class));

        assertEquals(403, assertThrows(ResponseStatusException.class,
            () -> adapter.autenticar(new IdentidadeGoogleVerificada("verified-google-subject", "admin@horizonte.com.br"))).getStatusCode().value());
    }
}
