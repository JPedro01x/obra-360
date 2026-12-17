package br.com.obra360.application.port.out;

import br.com.obra360.application.model.AtendimentoResumo;
import br.com.obra360.application.model.CurrentActor;
import br.com.obra360.application.model.NovaSolicitacaoAtendimento;
import br.com.obra360.application.model.PaginaAtendimentos;
import br.com.obra360.application.model.RespostaAtendimento;
import java.util.List;

public interface AtendimentoPort {
    List<AtendimentoResumo> listar(long empresaId, CurrentActor ator);
    PaginaAtendimentos buscarPagina(long empresaId, CurrentActor ator, int page, int size,
        String status, String categoria);
    AtendimentoResumo criar(long empresaId, CurrentActor ator, NovaSolicitacaoAtendimento solicitacao);
    AtendimentoResumo responder(long empresaId, CurrentActor ator, long solicitacaoId,
        RespostaAtendimento resposta);
}
