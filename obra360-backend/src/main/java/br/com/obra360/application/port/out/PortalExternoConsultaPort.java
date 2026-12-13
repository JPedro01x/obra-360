package br.com.obra360.application.port.out;

import br.com.obra360.application.service.ModeloDocumento;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public interface PortalExternoConsultaPort {
    record Plano(Long id, String nome, int revisao) {}
    record DocumentoPlano(Long id, String nome, int revisao, ModeloDocumento documento) {}
    record Projeto(Long id, String nome, LocalDate entrega, Double progresso) {}
    record Unidade(Long id, Long projetoObraId, String codigo, String situacao, BigDecimal area,
                   BigDecimal valorTabela, boolean reservadaPorVoce) {}
    record Contrato(String numero, BigDecimal valor, LocalDate termino) {}
    record Cotacao(String codigo, BigDecimal valor, Integer prazo, String situacao) {}
    record Requisicao(Long id, Long acessoId, String material, BigDecimal quantidade, Long projetoObraId) {}
    record Resumo(String perfil, List<AcessosExternosPort.Acesso> acessos, List<Projeto> projetos,
                  List<Unidade> unidades, List<Contrato> contratos, List<Cotacao> cotacoes,
                  List<Requisicao> requisicoes, List<AcessosExternosPort.Chamado> chamados) {}

    List<Plano> listarPlantas(Long empresaId, Long clienteId, Long unidadeId);
    DocumentoPlano consultarPlanta(Long empresaId, Long clienteId, Long unidadeId, Long modeloId);
    Resumo consultarResumo(Long empresaId, Long usuarioId);
}
