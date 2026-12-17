package br.com.obra360.application.model;

import java.util.List;

public record AtribuicaoResponsaveisProjeto(Long equipeId,
                                             List<FuncionarioAtribuicaoProjeto> funcionarios,
                                             String motivo) {
    public AtribuicaoResponsaveisProjeto {
        funcionarios = List.copyOf(funcionarios);
    }
}
