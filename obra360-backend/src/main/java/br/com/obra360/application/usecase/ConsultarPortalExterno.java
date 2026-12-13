package br.com.obra360.application.usecase;

import br.com.obra360.application.port.out.PortalExternoConsultaPort;
import java.util.List;

public class ConsultarPortalExterno {
    private final PortalExternoConsultaPort port;
    public ConsultarPortalExterno(PortalExternoConsultaPort port) { this.port = port; }

    public List<PortalExternoConsultaPort.Plano> listarPlantas(Long empresaId, Long clienteId, Long unidadeId) {
        return port.listarPlantas(empresaId, clienteId, unidadeId);
    }

    public PortalExternoConsultaPort.DocumentoPlano consultarPlanta(Long empresaId, Long clienteId,
                                                                      Long unidadeId, Long modeloId) {
        return port.consultarPlanta(empresaId, clienteId, unidadeId, modeloId);
    }

    public PortalExternoConsultaPort.Resumo consultarResumo(Long empresaId, Long usuarioId) {
        return port.consultarResumo(empresaId, usuarioId);
    }
}
