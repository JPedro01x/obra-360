package br.com.obra360.infrastructure.persistence.adapter;

import br.com.obra360.application.exception.AtendimentoConflitoException;
import br.com.obra360.application.exception.AtendimentoLimiteException;
import br.com.obra360.application.exception.AtendimentoNaoEncontradoException;
import br.com.obra360.application.model.AtendimentoResumo;
import br.com.obra360.application.model.CurrentActor;
import br.com.obra360.application.model.NovaSolicitacaoAtendimento;
import br.com.obra360.application.model.PaginaAtendimentos;
import br.com.obra360.application.model.RespostaAtendimento;
import br.com.obra360.application.port.out.AtendimentoPort;
import br.com.obra360.application.port.out.RegistrarAuditoriaOperacionalPort;
import br.com.obra360.domain.entity.SolicitacaoAtendimentoEntity;
import br.com.obra360.domain.entity.UsuarioEntity;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import jakarta.persistence.TypedQuery;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import java.time.OffsetDateTime;
import java.util.List;

@Repository
public class AtendimentoJpaAdapter implements AtendimentoPort {
    private final EntityManager entityManager;
    private final RegistrarAuditoriaOperacionalPort auditoria;

    public AtendimentoJpaAdapter(EntityManager entityManager, RegistrarAuditoriaOperacionalPort auditoria) {
        this.entityManager = entityManager;
        this.auditoria = auditoria;
    }

    @Override
    @Transactional(readOnly = true)
    public List<AtendimentoResumo> listar(long empresaId, CurrentActor ator) {
        String jpql = "select s from SolicitacaoAtendimentoEntity s where s.empresaId=:empresa" +
            (ator.superAdmin() ? "" : " and s.usuarioId=:usuario") + " order by s.id desc";
        TypedQuery<SolicitacaoAtendimentoEntity> query = entityManager.createQuery(jpql, SolicitacaoAtendimentoEntity.class)
            .setParameter("empresa", empresaId);
        if (!ator.superAdmin()) query.setParameter("usuario", ator.userId());
        return query.setMaxResults(200).getResultList().stream().map(AtendimentoJpaAdapter::resumo).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public PaginaAtendimentos buscarPagina(long empresaId, CurrentActor ator, int page, int size,
        String status, String categoria) {
        String where = " where s.empresaId=:empresa" + (ator.superAdmin() ? "" : " and s.usuarioId=:usuario") +
            (status == null ? "" : " and s.status=:status") + (categoria == null ? "" : " and s.categoria=:categoria");
        TypedQuery<Long> count = entityManager.createQuery("select count(s) from SolicitacaoAtendimentoEntity s" + where, Long.class);
        TypedQuery<SolicitacaoAtendimentoEntity> rows = entityManager.createQuery(
            "select s from SolicitacaoAtendimentoEntity s" + where + " order by s.id desc", SolicitacaoAtendimentoEntity.class);
        bind(count, empresaId, ator, status, categoria);
        bind(rows, empresaId, ator, status, categoria);
        List<AtendimentoResumo> items = rows.setFirstResult(page * size).setMaxResults(size).getResultList()
            .stream().map(AtendimentoJpaAdapter::resumo).toList();
        return new PaginaAtendimentos(items, count.getSingleResult(), page, size);
    }

    @Override
    @Transactional
    public AtendimentoResumo criar(long empresaId, CurrentActor ator, NovaSolicitacaoAtendimento solicitacao) {
        UsuarioEntity usuario = entityManager.find(UsuarioEntity.class, ator.userId(), LockModeType.PESSIMISTIC_WRITE);
        if (usuario == null || !empresaIdEquals(usuario, empresaId)) throw new AtendimentoNaoEncontradoException();
        long pendentes = entityManager.createQuery(
            "select count(s) from SolicitacaoAtendimentoEntity s where s.usuarioId=:usuario and s.status<>'CONCLUIDO'", Long.class)
            .setParameter("usuario", ator.userId()).getSingleResult();
        if (pendentes >= 20) throw new AtendimentoLimiteException("Você já possui 20 solicitações pendentes.");

        OffsetDateTime agora = OffsetDateTime.now();
        SolicitacaoAtendimentoEntity entity = new SolicitacaoAtendimentoEntity();
        entity.setEmpresaId(empresaId);
        entity.setUsuarioId(ator.userId());
        entity.setCategoria(solicitacao.categoria());
        entity.setAssunto(solicitacao.assunto().trim());
        entity.setDescricao(solicitacao.descricao().trim());
        entity.setStatus("ABERTO");
        entity.setCriadoEm(agora);
        entity.setAtualizadoEm(agora);
        entityManager.persist(entity);
        entityManager.flush();
        auditoria.registrar("ABRIR_ATENDIMENTO", "solicitacao_atendimento", entity.getId(), ator.userId());
        return resumo(entity);
    }

    @Override
    @Transactional
    public AtendimentoResumo responder(long empresaId, CurrentActor ator, long solicitacaoId, RespostaAtendimento resposta) {
        SolicitacaoAtendimentoEntity entity = entityManager.find(SolicitacaoAtendimentoEntity.class,
            solicitacaoId, LockModeType.PESSIMISTIC_WRITE);
        if (entity == null || !entity.getEmpresaId().equals(empresaId)) throw new AtendimentoNaoEncontradoException();
        if (entity.getVersao() != resposta.versao())
            throw new AtendimentoConflitoException("Solicitação alterada. Atualize antes de responder.");
        entity.setStatus(resposta.status());
        entity.setResposta(resposta.resposta().trim());
        entity.setAtualizadoEm(OffsetDateTime.now());
        auditoria.registrar("RESPONDER_ATENDIMENTO", "solicitacao_atendimento", entity.getId(), ator.userId());
        entityManager.flush();
        return resumo(entity);
    }

    private static void bind(TypedQuery<?> query, long empresaId, CurrentActor ator, String status, String categoria) {
        query.setParameter("empresa", empresaId);
        if (!ator.superAdmin()) query.setParameter("usuario", ator.userId());
        if (status != null) query.setParameter("status", status);
        if (categoria != null) query.setParameter("categoria", categoria);
    }

    private static boolean empresaIdEquals(UsuarioEntity usuario, long empresaId) {
        return usuario.getEmpresaId() != null && usuario.getEmpresaId() == empresaId;
    }

    private static AtendimentoResumo resumo(SolicitacaoAtendimentoEntity entity) {
        return new AtendimentoResumo(entity.getId(), entity.getEmpresaId(), entity.getUsuarioId(), entity.getCategoria(),
            entity.getAssunto(), entity.getDescricao(), entity.getStatus(), entity.getResposta(), entity.getCriadoEm(),
            entity.getAtualizadoEm(), entity.getVersao());
    }
}
