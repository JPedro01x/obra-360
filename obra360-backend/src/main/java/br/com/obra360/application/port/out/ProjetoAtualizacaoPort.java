package br.com.obra360.application.port.out;

import br.com.obra360.application.model.ProjetoAtualizacaoResultado;
import br.com.obra360.application.model.ProjetoNovo;

public interface ProjetoAtualizacaoPort {
    ProjetoAtualizacaoResultado atualizar(long empresaId, long usuarioAutorId, long projetoId, ProjetoNovo projeto);
}
