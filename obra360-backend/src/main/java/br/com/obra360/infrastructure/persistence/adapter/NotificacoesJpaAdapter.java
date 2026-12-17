package br.com.obra360.infrastructure.persistence.adapter;

import br.com.obra360.application.model.NotificacaoResumo;
import br.com.obra360.application.model.PaginaNotificacoes;
import br.com.obra360.application.port.out.NotificacoesPort;
import br.com.obra360.application.port.out.NotificacaoAudiencePort;
import br.com.obra360.application.port.out.NotificacaoWritePort;
import br.com.obra360.domain.entity.ProjetoObraEntity;
import br.com.obra360.domain.entity.UsuarioEntity;
import br.com.obra360.infrastructure.persistence.entity.NotificacaoEntity;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

@Repository
public class NotificacoesJpaAdapter implements NotificacoesPort, NotificacaoAudiencePort, NotificacaoWritePort {
    private final EntityManager entityManager;

    public NotificacoesJpaAdapter(EntityManager entityManager) {
        this.entityManager = entityManager;
    }

    @Override
    @Transactional(readOnly = true)
    public PaginaNotificacoes listar(long tenantId, long userId, int page, int pageSize) {
        List<NotificacaoResumo> items = entityManager.createQuery(
                        "select n from NotificacaoEntity n where n.empresaId = :tenant and n.usuarioId = :user "
                                + "order by n.id desc", NotificacaoEntity.class)
                .setParameter("tenant", tenantId)
                .setParameter("user", userId)
                .setFirstResult(page * pageSize)
                .setMaxResults(pageSize)
                .getResultList()
                .stream()
                .map(NotificacoesJpaAdapter::toModel)
                .toList();
        long unread = entityManager.createQuery(
                        "select count(n) from NotificacaoEntity n where n.empresaId = :tenant "
                                + "and n.usuarioId = :user and n.lidoEm is null", Long.class)
                .setParameter("tenant", tenantId)
                .setParameter("user", userId)
                .getSingleResult();
        long total = entityManager.createQuery(
                        "select count(n) from NotificacaoEntity n where n.empresaId = :tenant and n.usuarioId = :user",
                        Long.class)
                .setParameter("tenant", tenantId)
                .setParameter("user", userId)
                .getSingleResult();
        return new PaginaNotificacoes(items, unread, total);
    }

    @Override
    @Transactional
    public boolean marcarComoLida(long notificationId, long tenantId, long userId, OffsetDateTime readAt) {
        List<NotificacaoEntity> matches = entityManager.createQuery(
                        "select n from NotificacaoEntity n where n.id = :id and n.empresaId = :tenant "
                                + "and n.usuarioId = :user", NotificacaoEntity.class)
                .setParameter("id", notificationId)
                .setParameter("tenant", tenantId)
                .setParameter("user", userId)
                .setLockMode(LockModeType.PESSIMISTIC_WRITE)
                .setMaxResults(1)
                .getResultList();
        if (matches.isEmpty()) return false;
        NotificacaoEntity notification = matches.getFirst();
        if (notification.getLidoEm() == null) notification.setLidoEm(readAt);
        return true;
    }

    @Override
    @Transactional(readOnly = true)
    public boolean isActiveRecipient(long tenantId, long userId) {
        return entityManager.createQuery(
                        "select count(u) from UsuarioEntity u where u.id = :user and u.empresaId = :tenant and u.ativo = true",
                        Long.class)
                .setParameter("user", userId)
                .setParameter("tenant", tenantId)
                .getSingleResult() > 0;
    }

    @Override
    @Transactional(readOnly = true)
    public List<Long> projectRecipients(long tenantId, long projectId, Set<String> profiles) {
        List<ProjetoObraEntity> projects = entityManager.createQuery(
                        "select p from ProjetoObraEntity p where p.id = :project and p.empresaId = :tenant",
                        ProjetoObraEntity.class)
                .setParameter("project", projectId)
                .setParameter("tenant", tenantId)
                .setMaxResults(1)
                .getResultList();
        if (projects.isEmpty()) return List.of();
        Set<Long> recipients = new LinkedHashSet<>();
        Long engineer = projects.getFirst().getEngenheiroResponsavelId();
        if (engineer != null) recipients.add(engineer);
        recipients.addAll(entityManager.createQuery(
                        "select u.id from UsuarioEntity u where u.empresaId = :tenant and u.ativo = true and u.perfil in :profiles",
                        Long.class)
                .setParameter("tenant", tenantId)
                .setParameter("profiles", profiles)
                .getResultList());
        return List.copyOf(recipients);
    }

    @Override
    @Transactional(readOnly = true)
    public List<Long> companyRecipients(long tenantId, Set<String> profiles) {
        return entityManager.createQuery(
                        "select u.id from UsuarioEntity u where u.empresaId = :tenant and u.ativo = true and u.perfil in :profiles",
                        Long.class)
                .setParameter("tenant", tenantId)
                .setParameter("profiles", profiles)
                .getResultList();
    }

    @Override
    @Transactional
    public void save(long tenantId, long userId, String message, OffsetDateTime createdAt) {
        var notification = new NotificacaoEntity();
        notification.setEmpresaId(tenantId);
        notification.setUsuarioId(userId);
        notification.setMensagem(message);
        notification.setCriadoEm(createdAt);
        entityManager.persist(notification);
    }

    @Override
    @Transactional
    public boolean saveOnce(long tenantId, long userId, String eventKey, String message, OffsetDateTime createdAt) {
        if (isPostgres()) {
            return entityManager.createNativeQuery("""
                            INSERT INTO notificacao (empresa_id, usuario_id, mensagem, criado_em, chave_evento)
                            VALUES (:tenant, :user, :message, :created, :eventKey)
                            ON CONFLICT (empresa_id, usuario_id, chave_evento) DO NOTHING
                            """)
                    .setParameter("tenant", tenantId)
                    .setParameter("user", userId)
                    .setParameter("message", message)
                    .setParameter("created", createdAt)
                    .setParameter("eventKey", eventKey)
                    .executeUpdate() > 0;
        }
        List<NotificacaoEntity> existing = entityManager.createQuery(
                        "select n from NotificacaoEntity n where n.empresaId = :tenant "
                                + "and n.usuarioId = :user and n.chaveEvento = :eventKey", NotificacaoEntity.class)
                .setParameter("tenant", tenantId)
                .setParameter("user", userId)
                .setParameter("eventKey", eventKey)
                .setMaxResults(1)
                .getResultList();
        if (!existing.isEmpty()) return false;
        var notification = new NotificacaoEntity();
        notification.setEmpresaId(tenantId);
        notification.setUsuarioId(userId);
        notification.setMensagem(message);
        notification.setCriadoEm(createdAt);
        notification.setChaveEvento(eventKey);
        entityManager.persist(notification);
        return true;
    }

    private boolean isPostgres() {
        try {
            org.hibernate.Session session = entityManager.unwrap(org.hibernate.Session.class);
            if (session != null) {
                return session.doReturningWork(connection -> "PostgreSQL".equalsIgnoreCase(
                        connection.getMetaData().getDatabaseProductName()));
            }
        } catch (Exception ignored) {
            // Test doubles and providers without JDBC metadata use the portable path.
        }
        return false;
    }

    private static NotificacaoResumo toModel(NotificacaoEntity entity) {
        return new NotificacaoResumo(entity.getId(), entity.getEmpresaId(), entity.getUsuarioId(),
                entity.getMensagem(), entity.getChaveEvento(), entity.getCriadoEm(), entity.getLidoEm());
    }
}
