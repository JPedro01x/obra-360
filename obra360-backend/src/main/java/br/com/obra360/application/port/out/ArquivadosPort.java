package br.com.obra360.application.port.out;

import java.util.List;

public interface ArquivadosPort {
    Page listar(long empresaId, String categoria, int pagina);
    void restaurar(long empresaId, long usuarioId, String categoria, long id);
    void excluirDefinitivamente(long empresaId, long usuarioId, String categoria, long id, String nomeConfirmado);

    record Item(Long id, String nome) { }
    record Page(List<Item> items, boolean hasNext) { }
}
