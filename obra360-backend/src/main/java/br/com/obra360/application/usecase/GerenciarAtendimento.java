package br.com.obra360.application.usecase;

import br.com.obra360.application.exception.AcessoNegadoException;
import br.com.obra360.application.exception.EntradaInvalidaException;
import br.com.obra360.application.model.AtendimentoResumo;
import br.com.obra360.application.model.CurrentActor;
import br.com.obra360.application.model.NovaSolicitacaoAtendimento;
import br.com.obra360.application.model.PaginaAtendimentos;
import br.com.obra360.application.model.RespostaAtendimento;
import br.com.obra360.application.port.out.AtendimentoPort;
import br.com.obra360.application.port.out.CurrentActorPort;
import br.com.obra360.application.port.out.CurrentTenantPort;
import java.util.List;
import java.util.Set;

public final class GerenciarAtendimento {
    private static final Set<String> STATUS = Set.of("ABERTO", "EM_ANALISE", "CONCLUIDO");
    private static final Set<String> CATEGORIAS = Set.of("SUPORTE", "PRIVACIDADE", "EXPORTACAO", "EXCLUSAO", "CANCELAMENTO");

    private final AtendimentoPort atendimentos;
    private final CurrentActorPort atorAtual;
    private final CurrentTenantPort tenantAtual;

    public GerenciarAtendimento(AtendimentoPort atendimentos, CurrentActorPort atorAtual,
        CurrentTenantPort tenantAtual) {
        this.atendimentos = atendimentos;
        this.atorAtual = atorAtual;
        this.tenantAtual = tenantAtual;
    }

    public List<AtendimentoResumo> listar() {
        return atendimentos.listar(empresaAtual(), atorAtual.currentActor());
    }

    public PaginaAtendimentos listarPagina(int page, int size, String status, String categoria) {
        if (page < 0 || size < 1 || size > 100 || (long) page * size > Integer.MAX_VALUE)
            throw new EntradaInvalidaException("Página ou tamanho inválido.");
        if (status != null && !STATUS.contains(status))
            throw new EntradaInvalidaException("Situação inválida.");
        if (categoria != null && !CATEGORIAS.contains(categoria))
            throw new EntradaInvalidaException("Categoria inválida.");
        return atendimentos.buscarPagina(empresaAtual(), atorAtual.currentActor(), page, size, status, categoria);
    }

    public AtendimentoResumo criar(NovaSolicitacaoAtendimento solicitacao) {
        if (solicitacao == null || solicitacao.categoria() == null || !CATEGORIAS.contains(solicitacao.categoria()))
            throw new EntradaInvalidaException("Categoria inválida.");
        if (solicitacao.assunto() == null || solicitacao.assunto().isBlank() || solicitacao.assunto().length() > 150 ||
            solicitacao.descricao() == null || solicitacao.descricao().isBlank() || solicitacao.descricao().length() > 4000)
            throw new EntradaInvalidaException("Assunto ou descrição inválidos.");
        return atendimentos.criar(empresaAtual(), atorAtual.currentActor(), solicitacao);
    }

    public AtendimentoResumo responder(long id, RespostaAtendimento resposta) {
        CurrentActor ator = atorAtual.currentActor();
        if (!ator.superAdmin()) throw new AcessoNegadoException();
        if (id <= 0 || resposta == null || resposta.status() == null || !STATUS.contains(resposta.status()) || resposta.versao() < 0 ||
            resposta.resposta() == null || resposta.resposta().isBlank() || resposta.resposta().length() > 4000)
            throw new EntradaInvalidaException("Resposta ou situação inválida.");
        return atendimentos.responder(empresaAtual(), ator, id, resposta);
    }

    private long empresaAtual() {
        Long empresaId = tenantAtual.currentTenantId();
        if (empresaId == null || empresaId <= 0) throw new AcessoNegadoException();
        return empresaId;
    }
}
