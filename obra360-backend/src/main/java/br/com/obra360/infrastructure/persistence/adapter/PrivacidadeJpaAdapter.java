package br.com.obra360.infrastructure.persistence.adapter;

import br.com.obra360.application.model.PreferenciasPrivacidade;
import br.com.obra360.application.model.ResultadoAtualizacaoPrivacidade;
import br.com.obra360.application.port.out.PrivacidadePort;
import br.com.obra360.domain.entity.AceiteTermosEntity;
import br.com.obra360.domain.entity.UsuarioEntity;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import java.util.Optional;

@Repository
public class PrivacidadeJpaAdapter implements PrivacidadePort {
    private final EntityManager entityManager;
    public PrivacidadeJpaAdapter(EntityManager entityManager) { this.entityManager = entityManager; }

    @Override @Transactional(readOnly = true)
    public Optional<PreferenciasPrivacidade> buscarPreferencias(long usuarioId, String versao) {
        return buscarAceite(usuarioId, versao).map(aceite -> toModel(aceite, versao));
    }

    @Override @Transactional
    public ResultadoAtualizacaoPrivacidade salvarPreferencias(long usuarioId, Long empresaId, String versao,
            boolean aceitou, boolean marketing) {
        UsuarioEntity usuario = entityManager.find(UsuarioEntity.class, usuarioId, LockModeType.PESSIMISTIC_WRITE);
        if (usuario == null || empresaId == null || !empresaId.equals(usuario.getEmpresaId()))
            return new ResultadoAtualizacaoPrivacidade.UsuarioForaDaEmpresa();
        AceiteTermosEntity aceite = buscarAceite(usuarioId, versao).orElse(null);
        if (aceite == null) {
            if (!aceitou) return new ResultadoAtualizacaoPrivacidade.AceiteObrigatorio();
            aceite = new AceiteTermosEntity(usuarioId, versao);
            entityManager.persist(aceite);
        }
        aceite.definirMarketing(marketing);
        return new ResultadoAtualizacaoPrivacidade.Salvo(new PreferenciasPrivacidade(versao, true, aceite.aceitaMarketing()));
    }

    private Optional<AceiteTermosEntity> buscarAceite(long usuarioId, String versao) {
        return entityManager.createQuery("from AceiteTermosEntity e where e.usuarioId=:user and e.versao=:version", AceiteTermosEntity.class)
            .setParameter("user", usuarioId).setParameter("version", versao).getResultList().stream().findFirst();
    }

    private static PreferenciasPrivacidade toModel(AceiteTermosEntity aceite, String versao) {
        return new PreferenciasPrivacidade(versao, true, aceite.aceitaMarketing());
    }
}
