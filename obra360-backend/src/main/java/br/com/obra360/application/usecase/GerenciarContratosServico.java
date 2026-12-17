package br.com.obra360.application.usecase;

import br.com.obra360.application.model.ContratoServicoResumo;
import br.com.obra360.application.model.NovoContratoServico;
import br.com.obra360.application.port.out.ContratoServicoPort;
import java.util.List;

public final class GerenciarContratosServico {
    private final ContratoServicoPort contratos;
    public GerenciarContratosServico(ContratoServicoPort contratos) { this.contratos = contratos; }

    public List<ContratoServicoResumo> listarTodos(long empresaId) {
        if (empresaId <= 0) throw new IllegalArgumentException("Empresa inválida.");
        return contratos.listarTodos(empresaId);
    }

    public List<ContratoServicoResumo> listarPorProjeto(long empresaId, long projetoId) {
        if (empresaId <= 0 || projetoId <= 0) throw new IllegalArgumentException("Empresa e projeto devem ser válidos.");
        return contratos.listarPorProjeto(empresaId, projetoId);
    }

    public ContratoServicoResumo cadastrar(long empresaId, NovoContratoServico contrato) {
        if (empresaId <= 0 || contrato == null || contrato.projetoObraId() == null || contrato.projetoObraId() <= 0 ||
            contrato.fornecedorB2bId() == null || contrato.fornecedorB2bId() <= 0)
            throw new IllegalArgumentException("Empresa, projeto e fornecedor são obrigatórios.");
        if (contrato.numeroContrato() == null || contrato.numeroContrato().isBlank() || contrato.numeroContrato().length() > 50)
            throw new IllegalArgumentException("Número de contrato inválido.");
        if (contrato.valorTotal() == null || contrato.valorTotal().signum() < 0 ||
            (contrato.retencaoTecnicaPct() != null && (contrato.retencaoTecnicaPct().signum() < 0 || contrato.retencaoTecnicaPct().compareTo(new java.math.BigDecimal("100")) > 0)) ||
            (contrato.tempoLimiteSlaHoras() != null && contrato.tempoLimiteSlaHoras() <= 0))
            throw new IllegalArgumentException("Valor, retenção ou prazo SLA inválido.");
        if (contrato.dataInicio() == null || contrato.dataTermino() == null || contrato.dataTermino().isBefore(contrato.dataInicio()))
            throw new IllegalArgumentException("As datas do contrato são inválidas.");
        return contratos.cadastrar(empresaId, contrato);
    }
}
