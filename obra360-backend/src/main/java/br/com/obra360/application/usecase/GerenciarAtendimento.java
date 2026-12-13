package br.com.obra360.application.usecase;

import br.com.obra360.application.exception.AtendimentoException;
import br.com.obra360.application.port.out.AtendimentoPort;
import java.util.List;
import java.util.Set;

public class GerenciarAtendimento {
    private static final Set<String> STATUS = Set.of("ABERTO", "EM_ANALISE", "CONCLUIDO");
    private static final Set<String> CATEGORIAS = Set.of("SUPORTE", "PRIVACIDADE", "EXPORTACAO", "EXCLUSAO", "CANCELAMENTO");
    private final AtendimentoPort port;

    public GerenciarAtendimento(AtendimentoPort port) { this.port = port; }

    public List<AtendimentoPort.Solicitacao> listar(Long empresaId, Long usuarioId, boolean administrador) {
        return port.listar(empresaId, usuarioId, administrador);
    }

    public AtendimentoPort.Pagina paginar(Long empresaId, Long usuarioId, boolean administrador, int page,
            int size, String status, String categoria) {
        if (page < 0 || size < 1 || size > 100 || (long) page * size > Integer.MAX_VALUE)
            throw new AtendimentoException(AtendimentoException.Codigo.INVALIDO, "Página ou tamanho inválido.");
        if (status != null && !STATUS.contains(status)) throw new AtendimentoException(AtendimentoException.Codigo.INVALIDO, "Situação inválida.");
        if (categoria != null && !CATEGORIAS.contains(categoria)) throw new AtendimentoException(AtendimentoException.Codigo.INVALIDO, "Categoria inválida.");
        return port.paginar(empresaId, usuarioId, administrador, page, size, status, categoria);
    }

    public AtendimentoPort.Solicitacao abrir(Long empresaId, Long usuarioId, String categoria, String assunto, String descricao) {
        if (categoria == null || !CATEGORIAS.contains(categoria)) throw new AtendimentoException(AtendimentoException.Codigo.INVALIDO, "Categoria inválida.");
        return port.abrir(empresaId, usuarioId, categoria, assunto.trim(), descricao.trim());
    }

    public AtendimentoPort.Solicitacao responder(Long empresaId, Long id, Long autorId, long versao, String status, String resposta) {
        if (status == null || !STATUS.contains(status)) throw new AtendimentoException(AtendimentoException.Codigo.INVALIDO, "Situação inválida.");
        return port.responder(empresaId, id, autorId, versao, status, resposta.trim());
    }
}
