package br.com.obra360.application.usecase;

import br.com.obra360.application.exception.NotificacoesException;
import br.com.obra360.application.port.out.NotificacoesPort;
import java.time.OffsetDateTime;

public class ConsultarNotificacoes {
    private final NotificacoesPort port;

    public ConsultarNotificacoes(NotificacoesPort port) {
        this.port = port;
    }

    public NotificacoesPort.Pagina listar(Long empresaId, Long usuarioId, int page) {
        if (page < 0 || page > 100_000)
            throw new NotificacoesException(NotificacoesException.Codigo.INVALIDA, "Página inválida.");
        return port.listar(empresaId, usuarioId, page, 25);
    }

    public void marcarComoLida(Long empresaId, Long usuarioId, Long notificacaoId) {
        if (!port.marcarComoLida(empresaId, usuarioId, notificacaoId, OffsetDateTime.now()))
            throw new NotificacoesException(NotificacoesException.Codigo.NAO_ENCONTRADA, "Notificação não encontrada.");
    }
}
