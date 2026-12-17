package br.com.obra360.application.port.out;

import br.com.obra360.application.model.ProjetoObra;
import java.util.List;
import java.util.Optional;

public interface ProjetosObraPort {
    List<ProjetoObra> listarTodos();
    List<ProjetoObra> listarPorEmpresa(long empresaId);
    Optional<ProjetoObra> buscar(long id);
    ProjetoObra salvar(ProjetoObra projeto);
}
