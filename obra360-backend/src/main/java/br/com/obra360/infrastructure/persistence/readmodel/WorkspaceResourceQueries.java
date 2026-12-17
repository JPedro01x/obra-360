package br.com.obra360.infrastructure.persistence.readmodel;

import java.util.Map;
import java.util.List;

/** Whitelist de consultas por recurso usadas pelas leituras do workspace. */
public final class WorkspaceResourceQueries {
    private static final String PROJECT_SCOPE = "e.projetoObraId in (select p.id from ProjetoObraEntity p where p.empresaId = :tenant)";

    public static final Map<String, String> QUERIES = Map.ofEntries(
        Map.entry("acessos", "from AcessoExternoEntity e where e.empresaId = :tenant"),
        Map.entry("fornecedores", "from FornecedorB2BEntity e where e.arquivado = false and e.empresaId = :tenant"),
        Map.entry("movimentacoes", "from MovimentacaoEstoqueEntity e where e.itemEstoqueId in (select i.id from ItemEstoqueEntity i where i.empresaId = :tenant)"),
        Map.entry("consumos", "from ConsumoOrdemEntity e where e.itemEstoqueId in (select i.id from ItemEstoqueEntity i where i.empresaId = :tenant)"),
        Map.entry("usuarios", "from UsuarioEntity e where e.empresaId = :tenant"),
        Map.entry("projetos", "from ProjetoObraEntity e where e.arquivado = false and e.empresaId = :tenant"),
        Map.entry("estoque", "from ItemEstoqueEntity e where e.arquivado = false and e.empresaId = :tenant and " + PROJECT_SCOPE),
        Map.entry("documentos", "from DocumentoProjetoEntity e where e.arquivado = false and " + PROJECT_SCOPE),
        Map.entry("cronograma", "from EtapaCronogramaEntity e where " + PROJECT_SCOPE),
        Map.entry("qualidade", "from OcorrenciaQualidadeEntity e where " + PROJECT_SCOPE),
        Map.entry("equipes", "from EquipeTrabalhoEntity e where e.arquivado = false and " + PROJECT_SCOPE),
        Map.entry("unidades", "from UnidadeImobiliariaEntity e where " + PROJECT_SCOPE),
        Map.entry("contratos", "from ContratoServicoEntity e where e.empresaId = :tenant and " + PROJECT_SCOPE),
        Map.entry("cotacoes", "from CotacaoB2BEntity e where e.empresaId = :tenant"),
        Map.entry("compras", "from RequisicaoCompraEntity e where e.empresaId = :tenant"),
        Map.entry("coberturas", "from CoberturaGarantiaEntity e where e.empresaId = :tenant"),
        Map.entry("auditoria", "from LogAuditoriaEntity e where e.empresaId = :tenant"),
        Map.entry("ordens", "from SolicitacaoServicoEntity e where e.contratoServicoId in (select c.id from ContratoServicoEntity c where c.empresaId = :tenant)"),
        Map.entry("garantias", "from GarantiaPosVendaEntity e where e.unidadeImobiliariaId in (select u.id from UnidadeImobiliariaEntity u where u.projetoObraId in (select p.id from ProjetoObraEntity p where p.empresaId = :tenant))")
    );

    public static final Map<String, List<String>> LIST_FIELDS = Map.ofEntries(
        Map.entry("acessos", List.of("usuarioId","perfil","projetoObraId","unidadeImobiliariaId","fornecedorB2bId")),
        Map.entry("fornecedores", List.of("razaoSocial","cnpj","categoriaFornecimento","statusHomologacao")),
        Map.entry("movimentacoes", List.of("itemEstoqueId","tipoMovimentacao","quantidade","valorTotal","ordemServicoId","dataMovimentacao")),
        Map.entry("consumos", List.of("ordemServicoId","itemEstoqueId","quantidadeUtilizada","custoTotalInsumo","dataConsumo")),
        Map.entry("usuarios", List.of("nome","email","perfil","ativo")),
        Map.entry("projetos", List.of("nome","areaTotalM2","vgvEstimado","dataInicio","dataPrevisaoFim")),
        Map.entry("estoque", List.of("sku","nome","quantidadeAtual","unidadeMedida","estoqueMinimo","custoUnitarioMedio")),
        Map.entry("documentos", List.of("projetoObraId","titulo","tipoDocumento","nomeArquivo","versao","dataCriacao")),
        Map.entry("cronograma", List.of("nomeEtapa","ordemExecucao","dataInicioPrevista","dataFimPrevista","percentualExecutado")),
        Map.entry("qualidade", List.of("titulo","normaRegulamentadora","grauSeveridade","statusPlanoAcao","dataCriacao")),
        Map.entry("equipes", List.of("nomeEquipe","especialidade","quantidadeOperarios","projetoObraId")),
        Map.entry("ordens", List.of("codigoProtocolo","descricao","statusOs","dataLimiteSla","exigeMaterial","justificativaAtraso","solicitanteEncerramentoId","aprovadorEncerramentoId")),
        Map.entry("contratos", List.of("numeroContrato","valorTotal","retencaoTecnicaPct","dataInicio","dataTermino","ativo")),
        Map.entry("cotacoes", List.of("codigoCotacao","valorProposta","prazoEntregaDias","statusCotacao","requisicaoCompraId","fornecedorB2bId")),
        Map.entry("compras", List.of("itemEstoqueId","quantidade","justificativa","status","cotacaoSelecionadaId","aprovadorGestaoId","aprovadorFinanceiroId","numeroPedido","dataRecebimento")),
        Map.entry("unidades", List.of("codigoUnidade","areaPrivativaM2","valorTabela","statusVenda")),
        Map.entry("coberturas", List.of("unidadeId","categoria","dataInicio","dataFim","descricao","ativo")),
        Map.entry("auditoria", List.of("acao","entidadeAfetada","entidadeId","usuarioId","dataHora")),
        Map.entry("garantias", List.of("codigoChamado","descricaoDefeito","categoriaDefeito","statusChamado","dataAbertura","situacaoCobertura","vistoriaEm","ordemServicoId"))
    );

    private WorkspaceResourceQueries() {}
}
