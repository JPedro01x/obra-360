package br.com.obra360.application.service;
import br.com.obra360.domain.entity.*;
import br.com.obra360.infrastructure.security.TenantContext;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.OffsetDateTime;
import java.util.LinkedHashSet;
import java.util.Set;

@Service @Transactional
public class NotificacaoService {
    private final EntityManager em;
    public NotificacaoService(EntityManager em) {this.em=em;}
    public void send(Long recipient,String message) {
        var user=activeRecipient(recipient);
        if(user==null || message==null || message.isBlank()) return;
        var notification=new NotificacaoEntity();notification.setEmpresaId(user.getEmpresaId());notification.setUsuarioId(recipient);
        notification.setMensagem(shortMessage(message));notification.setCriadoEm(OffsetDateTime.now());em.persist(notification);
    }

    public void sendOnce(Long recipient,String eventKey,String message) {
        sendOnceForCompany(TenantContext.getCurrentTenant(), recipient, eventKey, message);
    }

    public void sendOnceForCompany(Long tenant, Long recipient, String eventKey, String message) {
        var user = activeRecipient(tenant, recipient);
        if(user==null || eventKey==null || eventKey.isBlank() || message==null || message.isBlank()) return;
        String key=eventKey.substring(0,Math.min(180,eventKey.length()));
        if(!isPostgres()) {
            var existing=em.createQuery("select n from NotificacaoEntity n where n.empresaId=:tenant and n.usuarioId=:user and n.chaveEvento=:eventKey",NotificacaoEntity.class)
                .setParameter("tenant",tenant).setParameter("user",recipient).setParameter("eventKey",key).getResultList();
            if(!existing.isEmpty()) return;
            var notification=new NotificacaoEntity();notification.setEmpresaId(tenant);notification.setUsuarioId(recipient);
            notification.setMensagem(shortMessage(message));notification.setCriadoEm(OffsetDateTime.now());notification.setChaveEvento(key);em.persist(notification);return;
        }
        em.createNativeQuery("""
            INSERT INTO notificacao (empresa_id,usuario_id,mensagem,criado_em,chave_evento)
            VALUES (:tenant,:user,:message,:created,:eventKey)
            ON CONFLICT (empresa_id,usuario_id,chave_evento) DO NOTHING
            """)
            .setParameter("tenant",tenant).setParameter("user",recipient)
            .setParameter("message",shortMessage(message)).setParameter("created",OffsetDateTime.now())
            .setParameter("eventKey",key)
            .executeUpdate();
    }

    private boolean isPostgres() {
        try {
            org.hibernate.Session session=em.unwrap(org.hibernate.Session.class);
            if(session!=null)return session.doReturningWork(connection->"PostgreSQL".equalsIgnoreCase(connection.getMetaData().getDatabaseProductName()));
        } catch(Exception ignored) { /* Test doubles and providers without JDBC metadata use the portable path. */ }
        EntityManagerFactory factory=em.getEntityManagerFactory();
        if(factory==null) return false;
        var properties=factory.getProperties();
        Object url=properties.getOrDefault("jakarta.persistence.jdbc.url",properties.get("hibernate.connection.url"));
        return url instanceof String value && value.startsWith("jdbc:postgresql:");
    }

    public void notifyProject(Long projectId,Long actor,String eventKey,String message,Set<String> profiles) {
        Long tenant=TenantContext.getCurrentTenant();
        if(tenant==null || projectId==null || profiles==null || profiles.isEmpty()) return;
        var projects=em.createQuery("select p from ProjetoObraEntity p where p.id=:id and p.empresaId=:tenant",ProjetoObraEntity.class)
            .setParameter("id",projectId).setParameter("tenant",tenant).getResultList();
        if(projects.isEmpty()) return;
        ProjetoObraEntity project=projects.get(0);
        LinkedHashSet<Long> recipients=new LinkedHashSet<>();
        if(project.getEngenheiroResponsavelId()!=null) recipients.add(project.getEngenheiroResponsavelId());
        recipients.addAll(em.createQuery("select u.id from UsuarioEntity u where u.empresaId=:tenant and u.ativo=true and u.perfil in :profiles",Long.class)
            .setParameter("tenant",tenant).setParameter("profiles",profiles).getResultList());
        for(Long recipient:recipients) if(!recipient.equals(actor)) sendOnce(recipient,eventKey,message);
    }

    public void notifyCompanyProfiles(Long actor,String eventKey,String message,Set<String> profiles) {
        Long tenant=TenantContext.getCurrentTenant();
        if(tenant==null || profiles==null || profiles.isEmpty()) return;
        var recipients=em.createQuery("select u.id from UsuarioEntity u where u.empresaId=:tenant and u.ativo=true and u.perfil in :profiles",Long.class)
            .setParameter("tenant",tenant).setParameter("profiles",profiles).getResultList();
        for(Long recipient:recipients) if(!recipient.equals(actor)) sendOnce(recipient,eventKey,message);
    }

    private UsuarioEntity activeRecipient(Long recipient) {
        return activeRecipient(TenantContext.getCurrentTenant(), recipient);
    }

    private UsuarioEntity activeRecipient(Long tenant, Long recipient) {
        if(recipient==null || tenant==null) return null;
        var user=em.find(UsuarioEntity.class,recipient);
        return user!=null && tenant.equals(user.getEmpresaId()) && Boolean.TRUE.equals(user.getAtivo()) ? user : null;
    }

    private String shortMessage(String message) {
        return message.substring(0,Math.min(500,message.length()));
    }
}
