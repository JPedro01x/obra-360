package br.com.obra360.application.service;

import br.com.obra360.domain.entity.UsuarioEntity;
import br.com.obra360.infrastructure.security.JwtService;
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
    void requiresExplicitAuthorizationAndBindsOnlyTheExistingActiveAccount() {
        EntityManager em = mock(EntityManager.class);
        JwtService tokens = mock(JwtService.class);
        TypedQuery<UsuarioEntity> linked = mock(TypedQuery.class, RETURNS_SELF);
        TypedQuery<UsuarioEntity> candidates = mock(TypedQuery.class, RETURNS_SELF);
        when(em.createQuery(contains("u.googleSubject"), eq(UsuarioEntity.class))).thenReturn(linked);
        when(em.createQuery(contains("lower(u.email)"), eq(UsuarioEntity.class))).thenReturn(candidates);
        when(linked.getResultList()).thenReturn(List.of());
        var user = UsuarioEntity.builder().id(1L).empresaId(2L).email("authorized@gmail.com")
            .perfil("SUPER_ADMIN").ativo(true).build();
        when(candidates.getResultList()).thenReturn(List.of(user));
        when(tokens.issue(user)).thenReturn("session");
        var service = spy(new GoogleIdentityService(mock(IntegrationConfig.class), em, tokens));
        Jwt verifiedIdentity = Jwt.withTokenValue("credential").header("alg", "RS256")
            .subject("verified-google-subject").claim("email", user.getEmail()).build();
        doReturn(verifiedIdentity).when(service).verify("credential", "nonce");

        assertEquals(403, assertThrows(ResponseStatusException.class,
            () -> service.login("credential", "nonce")).getStatusCode().value());
        user.setGoogleLoginAutorizado(true);
        user.setAtivo(false);
        assertEquals(401, assertThrows(ResponseStatusException.class,
            () -> service.login("credential", "nonce")).getStatusCode().value());
        assertNull(user.getGoogleSubject());
        user.setAtivo(true);

        assertEquals("session", service.login("credential", "nonce").get("token"));
        assertEquals("verified-google-subject", user.getGoogleSubject());
        assertFalse(user.isGoogleLoginAutorizado());
        assertEquals("SUPER_ADMIN", user.getPerfil());
        verify(tokens, times(1)).issue(user);
    }
}
