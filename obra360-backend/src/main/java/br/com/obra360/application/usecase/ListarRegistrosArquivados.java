package br.com.obra360.application.usecase;

import br.com.obra360.application.model.PaginaRegistrosArquivados;
import br.com.obra360.application.port.out.RegistrosArquivadosPort;
import java.util.Objects;
import java.util.Set;

public final class ListarRegistrosArquivados {
    private static final Set<String> CATEGORIAS = Set.of("documentos", "equipes", "materiais", "fornecedores", "modelos", "candidatos", "lancamentos");
    private final RegistrosArquivadosPort registros;

    public ListarRegistrosArquivados(RegistrosArquivadosPort registros) { this.registros = Objects.requireNonNull(registros); }

    public PaginaRegistrosArquivados executar(Long empresaId, String categoria, int page) {
        if (empresaId == null || empresaId <= 0 || categoria == null || !CATEGORIAS.contains(categoria) || page < 0 || page > Integer.MAX_VALUE / 25)
            throw new IllegalArgumentException("Categoria, empresa ou página inválida.");
        return registros.listar(empresaId, categoria, page, 25);
    }
}
