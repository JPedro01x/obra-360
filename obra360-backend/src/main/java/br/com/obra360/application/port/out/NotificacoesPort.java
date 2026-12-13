package br.com.obra360.application.port.out;

import java.time.OffsetDateTime;
import java.util.List;

public interface NotificacoesPort {
    record Notificacao(Long id, Long empresaId, Long usuarioId, String mensagem, String chaveEvento,
            OffsetDateTime criadoEm, OffsetDateTime lidoEm) {}
    record Pagina(List<Notificacao> items, long naoLidas, long total) {}

    Pagina listar(Long empresaId, Long usuarioId, int page, int size);
    boolean marcarComoLida(Long empresaId, Long usuarioId, Long notificacaoId, OffsetDateTime agora);
}
