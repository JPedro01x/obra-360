package br.com.obra360.application.usecase;

import br.com.obra360.application.exception.ArquivadosException;
import br.com.obra360.application.port.out.ArquivadosPort;
import java.util.Set;

public final class GerenciarArquivados {
    private static final Set<String> CATEGORIAS = Set.of("documentos", "projetos", "equipes", "materiais", "fornecedores", "modelos", "candidatos", "lancamentos");
    private final ArquivadosPort port;
    public GerenciarArquivados(ArquivadosPort port) { this.port = port; }

    public ArquivadosPort.Page listar(long empresaId, String categoria, int pagina) {
        validarCategoria(categoria);
        if (pagina < 0 || pagina > Integer.MAX_VALUE / 25) throw new ArquivadosException(ArquivadosException.Codigo.INVALIDO, "Página inválida.");
        return port.listar(empresaId, categoria, pagina);
    }

    public void restaurar(long empresaId, long usuarioId, String categoria, long id) {
        validarCategoria(categoria);
        port.restaurar(empresaId, usuarioId, categoria, id);
    }

    public void excluirDefinitivamente(long empresaId, long usuarioId, String categoria, long id, String nomeConfirmado) {
        validarCategoria(categoria);
        if (nomeConfirmado == null || nomeConfirmado.isBlank())
            throw new ArquivadosException(ArquivadosException.Codigo.INVALIDO, "Informe o nome para confirmar a exclusão.");
        port.excluirDefinitivamente(empresaId, usuarioId, categoria, id, nomeConfirmado);
    }

    private void validarCategoria(String categoria) {
        if (!CATEGORIAS.contains(categoria)) throw new ArquivadosException(ArquivadosException.Codigo.NAO_ENCONTRADO, "Categoria não encontrada.");
    }
}
