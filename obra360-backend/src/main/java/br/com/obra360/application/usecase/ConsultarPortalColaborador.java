package br.com.obra360.application.usecase;

import br.com.obra360.application.exception.PortalColaboradorException;
import br.com.obra360.application.port.out.PortalColaboradorPort;
import java.util.List;

public class ConsultarPortalColaborador {
    private final PortalColaboradorPort port;

    public ConsultarPortalColaborador(PortalColaboradorPort port) {
        this.port = port;
    }

    public PortalColaboradorPort.Perfil perfil(Long empresaId, Long usuarioId) {
        return port.consultarPerfil(empresaId, usuarioId)
                .orElseThrow(() -> naoEncontrado("Cadastro funcional ativo não encontrado para esta conta."));
    }

    public PortalColaboradorPort.PaginaPontos pontos(Long empresaId, Long usuarioId, int page) {
        if (page < 0 || page > 100_000)
            throw new PortalColaboradorException(PortalColaboradorException.Codigo.INVALIDO, "Página inválida.");
        return port.listarPontos(empresaId, usuarioId, page, 25);
    }

    public List<PortalColaboradorPort.Folha> folhas(Long empresaId, Long usuarioId) {
        return port.listarFolhas(empresaId, usuarioId, 120);
    }

    public PortalColaboradorPort.Demonstrativo demonstrativo(Long empresaId, Long usuarioId, Long folhaId) {
        return port.consultarDemonstrativo(empresaId, usuarioId, folhaId)
                .orElseThrow(() -> naoEncontrado("Demonstrativo não encontrado."));
    }

    private PortalColaboradorException naoEncontrado(String mensagem) {
        return new PortalColaboradorException(PortalColaboradorException.Codigo.NAO_ENCONTRADO, mensagem);
    }
}
