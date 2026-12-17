package br.com.obra360.application.port.out;

import br.com.obra360.application.model.AtribuicaoResponsaveisProjeto;

public interface AtribuirResponsaveisProjetoPort {
    int atribuir(long empresaId, long projetoId, long usuarioAutorId,
                 AtribuicaoResponsaveisProjeto atribuicao);
}
