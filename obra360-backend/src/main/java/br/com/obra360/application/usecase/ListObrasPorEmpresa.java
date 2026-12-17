package br.com.obra360.application.usecase;

import br.com.obra360.application.model.ObraCatalogoPage;
import br.com.obra360.application.exception.AcessoNegadoException;
import br.com.obra360.application.exception.EntradaInvalidaException;
import br.com.obra360.application.port.out.CurrentTenantPort;
import br.com.obra360.application.port.out.ObraCatalogoReadPort;

public class ListObrasPorEmpresa {
    private final ObraCatalogoReadPort readPort;
    private final CurrentTenantPort tenant;

    public ListObrasPorEmpresa(ObraCatalogoReadPort readPort, CurrentTenantPort tenant) {
        this.readPort = readPort;
        this.tenant = tenant;
    }

    public ObraCatalogoPage execute(int page, int size) {
        if (page < 0 || page > 1_000_000 || size < 1 || size > 100)
            throw new EntradaInvalidaException("Parâmetros de paginação inválidos.");
        Long empresaId = tenant.currentTenantId();
        if (empresaId == null || empresaId < 1) throw new AcessoNegadoException();
        return readPort.listar(empresaId, page, size);
    }
}
