package br.com.obra360.infrastructure.persistence.adapter;

import br.com.obra360.application.port.out.SessoesAcessoPort;
import br.com.obra360.domain.entity.SessaoEntity;
import br.com.obra360.domain.entity.UsuarioEntity;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import java.time.OffsetDateTime;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
@RequiredArgsConstructor
public class SessoesAcessoJpaAdapter implements SessoesAcessoPort {
    private final EntityManager em;

    @Override
    @Transactional(readOnly = true)
    public java.util.Optional<List<Sessao>> listarAtivas(Long usuarioId, OffsetDateTime agora, int limite) {
        var user = em.find(UsuarioEntity.class, usuarioId);
        if (user == null) return java.util.Optional.empty();
        var sessions = em.createQuery("select s from SessaoEntity s where s.usuarioId=:usuario and s.revogadoEm is null and s.expiraEm>:agora and s.versaoCredencial=:versao order by s.criadoEm desc", SessaoEntity.class)
                .setParameter("usuario", usuarioId).setParameter("agora", agora).setParameter("versao", user.getVersaoCredencial())
                .setMaxResults(limite).getResultList().stream()
                .map(s -> new Sessao(s.getId(), s.getCriadoEm(), s.getExpiraEm())).toList();
        return java.util.Optional.of(sessions);
    }

    @Override
    @Transactional
    public boolean revogar(Long usuarioId, String sessaoId, OffsetDateTime agora) {
        var session = em.find(SessaoEntity.class, sessaoId, LockModeType.PESSIMISTIC_WRITE);
        if (session == null || !usuarioId.equals(session.getUsuarioId())) return false;
        if (session.getRevogadoEm() == null) session.setRevogadoEm(agora);
        return true;
    }

    @Override
    @Transactional
    public boolean revogarTodas(Long usuarioId, OffsetDateTime agora) {
        var user = em.find(UsuarioEntity.class, usuarioId, LockModeType.PESSIMISTIC_WRITE);
        if (user == null) return false;
        user.setVersaoCredencial(user.getVersaoCredencial() + 1);
        em.createQuery("update SessaoEntity s set s.revogadoEm=:agora where s.usuarioId=:usuario and s.revogadoEm is null")
                .setParameter("agora", agora).setParameter("usuario", usuarioId).executeUpdate();
        return true;
    }
}
