package br.com.obra360.application.port.out;

import br.com.obra360.application.model.PortalColaborador;

import java.util.List;
import java.util.Optional;

public interface PortalColaboradorReadPort {
    Optional<PortalColaborador.Perfil> perfil(long empresaId, long usuarioId);
    Optional<PortalColaborador.PaginaPonto> ponto(long empresaId, long usuarioId, int page);
    Optional<List<PortalColaborador.FolhaResumo>> folhas(long empresaId, long usuarioId);
    Optional<PortalColaborador.Demonstrativo> demonstrativo(long empresaId, long usuarioId, long folhaId);
}
