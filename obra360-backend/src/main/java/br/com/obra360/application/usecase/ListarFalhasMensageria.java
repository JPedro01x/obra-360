package br.com.obra360.application.usecase;

import br.com.obra360.application.model.PaginaFalhasMensageria;
import br.com.obra360.application.port.out.MensageriaQuarentenaPort;
import java.util.Objects;

public final class ListarFalhasMensageria {
    private final MensageriaQuarentenaPort quarentena;
    public ListarFalhasMensageria(MensageriaQuarentenaPort quarentena) { this.quarentena = Objects.requireNonNull(quarentena); }

    public PaginaFalhasMensageria executar(Long empresaId, int page, int size) {
        if (empresaId == null || empresaId <= 0 || page < 0 || page > 100_000 || size < 1 || size > 100)
            throw new IllegalArgumentException("Página inválida.");
        return quarentena.listar(empresaId, page, size);
    }
}
