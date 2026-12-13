package br.com.obra360.infrastructure.persistence.adapter;

import br.com.obra360.application.port.out.NotificacoesPort;
import br.com.obra360.domain.entity.NotificacaoEntity;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import java.time.OffsetDateTime;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
@RequiredArgsConstructor
public class NotificacoesJpaAdapter implements NotificacoesPort {
    private final EntityManager em;

    @Override
    @Transactional(readOnly = true)
    public Pagina listar(Long empresaId, Long usuarioId, int page, int size) {
        String where = " from NotificacaoEntity n where n.empresaId=:empresa and n.usuarioId=:usuario";
        var items = em.createQuery("select n" + where + " order by n.id desc", NotificacaoEntity.class)
                .setParameter("empresa", empresaId).setParameter("usuario", usuarioId)
                .setFirstResult(page * size).setMaxResults(size).getResultList().stream()
                .map(NotificacoesJpaAdapter::dados).toList();
        long unread = em.createQuery("select count(n)" + where + " and n.lidoEm is null", Long.class)
                .setParameter("empresa", empresaId).setParameter("usuario", usuarioId).getSingleResult();
        long total = em.createQuery("select count(n)" + where, Long.class)
                .setParameter("empresa", empresaId).setParameter("usuario", usuarioId).getSingleResult();
        return new Pagina(items, unread, total);
    }

    @Override
    @Transactional
    public boolean marcarComoLida(Long empresaId, Long usuarioId, Long notificacaoId, OffsetDateTime agora) {
        var notification = em.find(NotificacaoEntity.class, notificacaoId, LockModeType.PESSIMISTIC_WRITE);
        if (notification == null || !empresaId.equals(notification.getEmpresaId())
                || !usuarioId.equals(notification.getUsuarioId())) return false;
        if (notification.getLidoEm() == null) notification.setLidoEm(agora);
        return true;
    }

    private static Notificacao dados(NotificacaoEntity notification) {
        return new Notificacao(notification.getId(), notification.getEmpresaId(), notification.getUsuarioId(),
                notification.getMensagem(), notification.getChaveEvento(), notification.getCriadoEm(), notification.getLidoEm());
    }
}
