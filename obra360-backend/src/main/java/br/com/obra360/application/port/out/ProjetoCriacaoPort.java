package br.com.obra360.application.port.out;

import br.com.obra360.application.model.ProjetoCriado;
import br.com.obra360.application.model.ProjetoNovo;

public interface ProjetoCriacaoPort {
    ProjetoCriado criar(long empresaId, long usuarioAutorId, ProjetoNovo projeto);
}
