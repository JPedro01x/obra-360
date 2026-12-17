package br.com.obra360.application.port.out;

import br.com.obra360.application.model.ProjetoParaArquivamento;
import java.util.List;

public interface ProjetoArquivamentoPort {
    ProjetoParaArquivamento buscar(long empresaId, long projetoId);
    void arquivar(long empresaId, long projetoId, long usuarioAutorId);
    void restaurar(long empresaId, long projetoId, long usuarioAutorId);
    List<ProjetoParaArquivamento> listarArquivados(long empresaId, int pagina);
}
