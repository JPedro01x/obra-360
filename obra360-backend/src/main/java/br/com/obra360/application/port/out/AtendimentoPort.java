package br.com.obra360.application.port.out;

import java.time.OffsetDateTime;
import java.util.List;

public interface AtendimentoPort {
    record Solicitacao(Long id, Long empresaId, Long usuarioId, String categoria, String assunto,
        String descricao, String status, String resposta, OffsetDateTime criadoEm,
        OffsetDateTime atualizadoEm, long versao) {}
    record Pagina(List<Solicitacao> items, long total, int page, int size) {}

    List<Solicitacao> listar(Long empresaId, Long usuarioId, boolean administrador);
    Pagina paginar(Long empresaId, Long usuarioId, boolean administrador, int page, int size,
        String status, String categoria);
    Solicitacao abrir(Long empresaId, Long usuarioId, String categoria, String assunto, String descricao);
    Solicitacao responder(Long empresaId, Long id, Long autorId, long versao, String status, String resposta);
}
