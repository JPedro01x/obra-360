package br.com.obra360.infrastructure.persistence.adapter;

import br.com.obra360.application.model.SessaoUsuarioResumo;
import br.com.obra360.application.port.out.GerenciarSessoesPort;
import br.com.obra360.domain.entity.SessaoEntity;
import br.com.obra360.domain.entity.UsuarioEntity;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.List;

@Repository
public class GerenciarSessoesJpaAdapter implements GerenciarSessoesPort {
    private final EntityManager entityManager;

    public GerenciarSessoesJpaAdapter(EntityManager entityManager) {
        this.entityManager = entityManager;
    }

    @Override
    @Transactional(readOnly = true)
    public List<SessaoUsuarioResumo> listar(long usuarioId, String sessaoAtualId) {
        UsuarioEntity usuario = entityManager.find(UsuarioEntity.class, usuarioId);
        if (usuario == null) return List.of();
        return entityManager.createQuery("select s from SessaoEntity s where s.usuarioId=:u and s.revogadoEm is null " +
                "and s.expiraEm>:now and s.versaoCredencial=:v order by s.criadoEm desc", SessaoEntity.class)
            .setParameter("u", usuario.getId()).setParameter("now", OffsetDateTime.now())
            .setParameter("v", usuario.getVersaoCredencial()).setMaxResults(100).getResultList().stream()
            .map(s -> new SessaoUsuarioResumo(s.getId(), s.getCriadoEm(), s.getExpiraEm(), s.getId().equals(sessaoAtualId)))
            .toList();
    }

    @Override
    @Transactional
    public boolean revogar(long usuarioId, String sessaoId) {
        SessaoEntity sessao = entityManager.find(SessaoEntity.class, sessaoId, LockModeType.PESSIMISTIC_WRITE);
        if (sessao == null || !Long.valueOf(usuarioId).equals(sessao.getUsuarioId())) return false;
        sessao.setRevogadoEm(OffsetDateTime.now());
        return true;
    }

    @Override
    @Transactional
    public boolean encerrar(long usuarioId, String sessaoAtualId) {
        SessaoEntity sessao = entityManager.find(SessaoEntity.class, sessaoAtualId, LockModeType.PESSIMISTIC_WRITE);
        if (sessao == null || !Long.valueOf(usuarioId).equals(sessao.getUsuarioId())) return false;
        sessao.setRevogadoEm(OffsetDateTime.now());
        sessao.setRefreshTokenHash(null);
        sessao.setRefreshExpiraEm(null);
        return true;
    }

    @Override
    @Transactional
    public void revogarTodas(long usuarioId) {
        UsuarioEntity usuario = entityManager.find(UsuarioEntity.class, usuarioId, LockModeType.PESSIMISTIC_WRITE);
        if (usuario == null) return;
        usuario.setVersaoCredencial(usuario.getVersaoCredencial() + 1);
        entityManager.createQuery("update SessaoEntity s set s.revogadoEm=:now where s.usuarioId=:u and s.revogadoEm is null")
            .setParameter("now", OffsetDateTime.now()).setParameter("u", usuario.getId()).executeUpdate();
    }
}
