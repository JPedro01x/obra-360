package br.com.obra360.application.usecase;

import br.com.obra360.application.model.PortalColaborador;
import br.com.obra360.application.port.out.PortalColaboradorReadPort;

import java.util.List;
import java.util.Optional;

public class ConsultarPortalColaborador {
    private final PortalColaboradorReadPort consultas;

    public ConsultarPortalColaborador(PortalColaboradorReadPort consultas) {
        this.consultas = consultas;
    }

    public Optional<PortalColaborador.Perfil> perfil(long usuarioId, long empresaId) {
        validarIdentidade(usuarioId, empresaId);
        return consultas.perfil(empresaId, usuarioId);
    }

    public Optional<PortalColaborador.PaginaPonto> ponto(long usuarioId, long empresaId, int page) {
        validarIdentidade(usuarioId, empresaId);
        if (page < 0 || page > 100_000) throw new IllegalArgumentException("Página inválida.");
        return consultas.ponto(empresaId, usuarioId, page);
    }

    public Optional<List<PortalColaborador.FolhaResumo>> folhas(long usuarioId, long empresaId) {
        validarIdentidade(usuarioId, empresaId);
        return consultas.folhas(empresaId, usuarioId);
    }

    public Optional<PortalColaborador.Demonstrativo> demonstrativo(long usuarioId, long empresaId, long folhaId) {
        validarIdentidade(usuarioId, empresaId);
        if (folhaId < 1) throw new IllegalArgumentException("Folha inválida.");
        return consultas.demonstrativo(empresaId, usuarioId, folhaId);
    }

    private void validarIdentidade(long usuarioId, long empresaId) {
        if (usuarioId < 1 || empresaId < 1) throw new IllegalArgumentException("Usuário e empresa devem ser válidos.");
    }
}
