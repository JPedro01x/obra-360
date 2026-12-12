package br.com.obra360.application.service;

import br.com.obra360.domain.entity.UsuarioEntity;
import br.com.obra360.infrastructure.security.JwtService;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import jakarta.persistence.TypedQuery;
import java.util.List;
import org.junit.jupiter.api.Test;
import br.com.obra360.application.port.out.VerificarIdentidadeGooglePort;
import br.com.obra360.application.service.GoogleIdentityService.Falha;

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
        var verifier = mock(VerificarIdentidadeGooglePort.class);
        var service = new GoogleIdentityService(verifier, new br.com.obra360.infrastructure.persistence.adapter.AcessoGoogleJpaAdapter(em, tokens));
        when(verifier.verify("credential", "nonce")).thenReturn(
            new VerificarIdentidadeGooglePort.Identidade("verified-google-subject", user.getEmail()));
        assertEquals(GoogleIdentityService.Motivo.SEM_AUTORIZACAO, assertThrows(Falha.class,
            () -> service.login("credential", "nonce")).motivo());
        user.setGoogleLoginAutorizado(true);
        user.setAtivo(false);
        assertEquals(GoogleIdentityService.Motivo.CONTA_INDISPONIVEL, assertThrows(Falha.class,
            () -> service.login("credential", "nonce")).motivo());
        assertNull(user.getGoogleSubject());
        user.setAtivo(true);

        assertEquals("session", service.login("credential", "nonce").get("token"));
        assertEquals("verified-google-subject", user.getGoogleSubject());
        assertFalse(user.isGoogleLoginAutorizado());
        assertEquals("SUPER_ADMIN", user.getPerfil());
        verify(tokens, times(1)).issue(user);

        when(em.find(UsuarioEntity.class, user.getId(), LockModeType.PESSIMISTIC_WRITE)).thenReturn(user);
        service.link(user.getId(), "credential", "nonce");
        when(verifier.verify("wrong-email", "nonce")).thenReturn(
            new VerificarIdentidadeGooglePort.Identidade("another-subject", "another@gmail.com"));
        assertEquals(GoogleIdentityService.Motivo.EMAIL_DIFERENTE,
            assertThrows(Falha.class, () -> service.link(user.getId(), "wrong-email", "nonce")).motivo());
        when(verifier.verify("wrong-subject", "nonce")).thenReturn(
            new VerificarIdentidadeGooglePort.Identidade("another-subject", user.getEmail()));
        assertEquals(GoogleIdentityService.Motivo.OUTRA_IDENTIDADE,
            assertThrows(Falha.class, () -> service.link(user.getId(), "wrong-subject", "nonce")).motivo());
        assertEquals("verified-google-subject", user.getGoogleSubject());
        verify(em, times(1)).persist(any(br.com.obra360.domain.entity.LogAuditoriaEntity.class));
    }
}
