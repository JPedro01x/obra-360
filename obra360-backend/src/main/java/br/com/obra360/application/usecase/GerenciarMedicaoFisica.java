package br.com.obra360.application.usecase;

import br.com.obra360.application.model.MedicaoFisicaComando;
import br.com.obra360.application.model.MedicaoFisicaRegistro;
import br.com.obra360.application.port.out.MedicaoFisicaMutationPort;

public class GerenciarMedicaoFisica {
    private final MedicaoFisicaMutationPort operacoes;

    public GerenciarMedicaoFisica(MedicaoFisicaMutationPort operacoes) {
        this.operacoes = operacoes;
    }

    public MedicaoFisicaRegistro criar(long empresaId, long usuarioId, MedicaoFisicaComando.Nova comando) {
        validarIdentidade(empresaId, usuarioId);
        if (comando == null) throw new IllegalArgumentException("Dados da medição são obrigatórios.");
        return operacoes.criar(empresaId, usuarioId, comando);
    }

    public MedicaoFisicaRegistro atualizar(long empresaId, long usuarioId, long medicaoId, MedicaoFisicaComando.Atualizacao comando) {
        validarIdentidade(empresaId, usuarioId);
        if (medicaoId < 1 || comando == null) throw new IllegalArgumentException("Medição e dados válidos são obrigatórios.");
        return operacoes.atualizar(empresaId, usuarioId, medicaoId, comando);
    }

    public MedicaoFisicaRegistro aprovar(long empresaId, long usuarioId, long medicaoId) {
        validarIdentidade(empresaId, usuarioId);
        if (medicaoId < 1) throw new IllegalArgumentException("Medição inválida.");
        return operacoes.aprovar(empresaId, usuarioId, medicaoId);
    }

    public MedicaoFisicaRegistro liberar(long empresaId, long usuarioId, long medicaoId) {
        validarIdentidade(empresaId, usuarioId);
        if (medicaoId < 1) throw new IllegalArgumentException("Medição inválida.");
        return operacoes.liberar(empresaId, usuarioId, medicaoId);
    }

    private void validarIdentidade(long empresaId, long usuarioId) {
        if (empresaId < 1 || usuarioId < 1) throw new IllegalArgumentException("Empresa e usuário devem ser válidos.");
    }
}
