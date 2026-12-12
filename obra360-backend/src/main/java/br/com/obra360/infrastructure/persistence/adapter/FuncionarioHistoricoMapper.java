package br.com.obra360.infrastructure.persistence.adapter;

import br.com.obra360.application.service.RhHistoricoService.Funcionario;
import br.com.obra360.domain.entity.RhFuncionarioEntity;

public final class FuncionarioHistoricoMapper {
    private FuncionarioHistoricoMapper() {}

    public static Funcionario dadosHistorico(RhFuncionarioEntity row) {
        return new Funcionario(row.getId(), row.getEmpresaId(), row.getMatricula(), row.getNome(), row.getSalarioBase(),
            row.getVinculo(), row.getSituacao(), row.getAdmissao(), row.getDesligamento(), row.getDepartamentoId(),
            row.getCargoId(), row.getProjetoObraId(), row.getEquipeId(), row.getUsuarioId(), row.getJornadaSemanalMinutos());
    }
}
