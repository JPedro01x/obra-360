package br.com.obra360.application.service;

import br.com.obra360.domain.entity.UsuarioEntity;
import br.com.obra360.domain.entity.NotificacaoEntity;
import br.com.obra360.infrastructure.security.TenantContext;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.Query;
import jakarta.persistence.TypedQuery;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;
import static org.junit.jupiter.api.Assertions.*;

class NotificacaoServiceTest {
    private final EntityManager em = mock(EntityManager.class);
    private final NotificacaoService service = new NotificacaoService(em);

    private void postgres() {
        EntityManagerFactory factory=mock(EntityManagerFactory.class);
        when(em.getEntityManagerFactory()).thenReturn(factory);
        when(factory.getProperties()).thenReturn(java.util.Map.of("jakarta.persistence.jdbc.url","jdbc:postgresql://localhost/test"));
    }

    @AfterEach void clearTenant() { TenantContext.clear(); }

    @Test void storesUniqueNotificationForAnActiveUserInTheCurrentCompany() {
        TenantContext.setCurrentTenant(7L);
        postgres();
        var user = UsuarioEntity.builder().id(11L).empresaId(7L).ativo(true).build();
        var insert = mock(Query.class, RETURNS_SELF);
        when(em.find(UsuarioEntity.class, 11L)).thenReturn(user);
        when(em.createNativeQuery(anyString())).thenReturn(insert);
        when(insert.executeUpdate()).thenReturn(1);

        service.sendOnce(11L, "projeto:91:criado", "Novo projeto: Residencial Aurora.");

        verify(em).createNativeQuery(argThat(sql -> sql.contains("ON CONFLICT") && sql.contains("chave_evento")));
        verify(insert).setParameter("tenant", 7L);
        verify(insert).setParameter("user", 11L);
        verify(insert).setParameter("eventKey", "projeto:91:criado");
        verify(insert).setParameter("message", "Novo projeto: Residencial Aurora.");
        verify(insert).executeUpdate();
    }

    @Test void doesNotInsertForInactiveOrCrossTenantRecipients() {
        TenantContext.setCurrentTenant(7L);
        when(em.find(UsuarioEntity.class, 11L))
            .thenReturn(UsuarioEntity.builder().id(11L).empresaId(8L).ativo(true).build());

        service.sendOnce(11L, "projeto:91:criado", "Novo projeto.");

        verify(em, never()).createNativeQuery(anyString());
    }

    @Test void doesNotInsertForInactiveUser() {
        TenantContext.setCurrentTenant(7L);
        when(em.find(UsuarioEntity.class, 11L))
            .thenReturn(UsuarioEntity.builder().id(11L).empresaId(7L).ativo(false).build());

        service.sendOnce(11L, "projeto:91:criado", "Novo projeto.");

        verify(em, never()).createNativeQuery(anyString());
    }

    @Test void persistsIdempotencyKeyWithPortablePathWhenDatabaseIsNotPostgres() {
        TenantContext.setCurrentTenant(7L);
        var user = UsuarioEntity.builder().id(11L).empresaId(7L).ativo(true).build();
        EntityManagerFactory factory=mock(EntityManagerFactory.class);
        TypedQuery<NotificacaoEntity> lookup=mock(TypedQuery.class);
        when(em.getEntityManagerFactory()).thenReturn(factory);
        when(factory.getProperties()).thenReturn(java.util.Map.of("jakarta.persistence.jdbc.url","jdbc:h2:mem:test"));
        when(em.find(UsuarioEntity.class,11L)).thenReturn(user);
        when(em.createQuery(anyString(),eq(NotificacaoEntity.class))).thenReturn(lookup);
        when(lookup.setParameter(anyString(),any())).thenReturn(lookup);
        when(lookup.getResultList()).thenReturn(java.util.List.of());

        service.sendOnce(11L,"evento:12","Aviso persistido");

        var captor=org.mockito.ArgumentCaptor.forClass(NotificacaoEntity.class);
        verify(em).persist(captor.capture());
        assertEquals("evento:12",captor.getValue().getChaveEvento());
        assertEquals(7L,captor.getValue().getEmpresaId());
        verify(em,never()).createNativeQuery(anyString());
    }

    @Test void repeatedEventForSameRecipientOnlyPersistsOneNotification() {
        TenantContext.setCurrentTenant(7L);
        var user=UsuarioEntity.builder().id(11L).empresaId(7L).ativo(true).build();
        EntityManagerFactory factory=mock(EntityManagerFactory.class);
        @SuppressWarnings("unchecked") TypedQuery<NotificacaoEntity> lookup=mock(TypedQuery.class);
        var saved=new NotificacaoEntity();saved.setChaveEvento("os:22:criada");
        when(em.getEntityManagerFactory()).thenReturn(factory);
        when(factory.getProperties()).thenReturn(java.util.Map.of("jakarta.persistence.jdbc.url","jdbc:h2:mem:test"));
        when(em.find(UsuarioEntity.class,11L)).thenReturn(user);
        when(em.createQuery(anyString(),eq(NotificacaoEntity.class))).thenReturn(lookup);
        when(lookup.setParameter(anyString(),any())).thenReturn(lookup);
        when(lookup.getResultList()).thenReturn(java.util.List.of(),java.util.List.of(saved));

        service.sendOnce(11L,"os:22:criada","Nova OS");
        service.sendOnce(11L,"os:22:criada","Nova OS");

        verify(em,times(1)).persist(any(NotificacaoEntity.class));
    }
}
