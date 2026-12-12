package br.com.obra360.infrastructure.persistence.adapter;

import br.com.obra360.application.port.out.AtendimentoPort;
import br.com.obra360.application.service.OperacaoService;
import br.com.obra360.application.usecase.GerenciarAtendimento;
import br.com.obra360.domain.entity.SolicitacaoAtendimentoEntity;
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
public class AtendimentoJpaAdapter implements AtendimentoPort {
    private final EntityManager em;
    private final OperacaoService operation;

    @Override @Transactional(readOnly = true)
    public List<Solicitacao> listar(Long empresaId, Long usuarioId, boolean administrador) {
        String jpql = "select s from SolicitacaoAtendimentoEntity s where s.empresaId=:empresa"
            + (administrador ? "" : " and s.usuarioId=:usuario") + " order by s.id desc";
        var query = em.createQuery(jpql, SolicitacaoAtendimentoEntity.class).setParameter("empresa", empresaId);
        if (!administrador) query.setParameter("usuario", usuarioId);
        return query.setMaxResults(200).getResultList().stream().map(AtendimentoJpaAdapter::dados).toList();
    }

    @Override @Transactional(readOnly = true)
    public Pagina paginar(Long empresaId, Long usuarioId, boolean administrador, int page, int size,
            String status, String categoria) {
        String where = " where s.empresaId=:empresa" + (administrador ? "" : " and s.usuarioId=:usuario")
            + (status == null ? "" : " and s.status=:status") + (categoria == null ? "" : " and s.categoria=:categoria");
        var count = em.createQuery("select count(s) from SolicitacaoAtendimentoEntity s" + where, Long.class);
        var items = em.createQuery("select s from SolicitacaoAtendimentoEntity s" + where + " order by s.id desc", SolicitacaoAtendimentoEntity.class);
        for (var query : List.of(count, items)) {
            query.setParameter("empresa", empresaId);
            if (!administrador) query.setParameter("usuario", usuarioId);
            if (status != null) query.setParameter("status", status);
            if (categoria != null) query.setParameter("categoria", categoria);
        }
        return new Pagina(items.setFirstResult(page * size).setMaxResults(size).getResultList().stream()
            .map(AtendimentoJpaAdapter::dados).toList(), count.getSingleResult(), page, size);
    }

    @Override @Transactional
    public Solicitacao abrir(Long empresaId, Long usuarioId, String categoria, String assunto, String descricao) {
        var usuario = em.find(UsuarioEntity.class, usuarioId, LockModeType.PESSIMISTIC_WRITE);
        if (usuario == null || !empresaId.equals(usuario.getEmpresaId())) throw notFound();
        long pendentes = em.createQuery("select count(s) from SolicitacaoAtendimentoEntity s where s.empresaId=:empresa and s.usuarioId=:usuario and s.status<>'CONCLUIDO'", Long.class)
            .setParameter("empresa", empresaId).setParameter("usuario", usuarioId).getSingleResult();
        if (pendentes >= 20) throw new GerenciarAtendimento.Falha(GerenciarAtendimento.Codigo.CONFLITO,
            "Você já possui 20 solicitações pendentes.");
        var row = new SolicitacaoAtendimentoEntity();
        row.setEmpresaId(empresaId); row.setUsuarioId(usuarioId); row.setCategoria(categoria);
        row.setAssunto(assunto); row.setDescricao(descricao); row.setStatus("ABERTO");
        row.setCriadoEm(OffsetDateTime.now()); row.setAtualizadoEm(row.getCriadoEm()); em.persist(row);
        em.flush(); operation.audit("ABRIR_ATENDIMENTO", "solicitacao_atendimento", row.getId(), usuarioId);
        return dados(row);
    }

    @Override @Transactional
    public Solicitacao responder(Long empresaId, Long id, Long autorId, long versao, String status, String resposta) {
        var row = em.find(SolicitacaoAtendimentoEntity.class, id, LockModeType.PESSIMISTIC_WRITE);
        if (row == null || !empresaId.equals(row.getEmpresaId())) throw notFound();
        if (row.getVersao() != versao) throw new GerenciarAtendimento.Falha(GerenciarAtendimento.Codigo.CONFLITO,
            "Solicitação alterada. Atualize antes de responder.");
        row.setStatus(status); row.setResposta(resposta); row.setAtualizadoEm(OffsetDateTime.now());
        operation.audit("RESPONDER_ATENDIMENTO", "solicitacao_atendimento", row.getId(), autorId);
        em.flush(); return dados(row);
    }

    private static Solicitacao dados(SolicitacaoAtendimentoEntity row) {
        return new Solicitacao(row.getId(), row.getEmpresaId(), row.getUsuarioId(), row.getCategoria(), row.getAssunto(),
            row.getDescricao(), row.getStatus(), row.getResposta(), row.getCriadoEm(), row.getAtualizadoEm(), row.getVersao());
    }

    private static GerenciarAtendimento.Falha notFound() {
        return new GerenciarAtendimento.Falha(GerenciarAtendimento.Codigo.NAO_ENCONTRADO, "Solicitação não encontrada nesta empresa.");
    }
}
