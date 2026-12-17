package br.com.obra360.application.port.out;

import br.com.obra360.application.model.PaginaRegistrosArquivados;

public interface RegistrosArquivadosPort {
    PaginaRegistrosArquivados listar(long empresaId, String categoria, int page, int size);
}
