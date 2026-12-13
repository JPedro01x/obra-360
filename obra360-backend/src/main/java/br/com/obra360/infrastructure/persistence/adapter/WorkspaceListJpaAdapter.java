package br.com.obra360.infrastructure.persistence.adapter;

import br.com.obra360.application.port.out.WorkspaceListPort;
import jakarta.persistence.EntityManager;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.beans.BeanWrapperImpl;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Repository
@RequiredArgsConstructor
public class WorkspaceListJpaAdapter implements WorkspaceListPort {
    private static final Map<String, String> QUERIES = Map.ofEntries(
        Map.entry("fornecedores", "from FornecedorB2BEntity e where e.arquivado = false and e.empresaId = :tenant"),
        Map.entry("movimentacoes", "from MovimentacaoEstoqueEntity e where e.itemEstoqueId in (select i.id from ItemEstoqueEntity i where i.empresaId = :tenant)"),
        Map.entry("consumos", "from ConsumoOrdemEntity e where e.itemEstoqueId in (select i.id from ItemEstoqueEntity i where i.empresaId = :tenant)"),
        Map.entry("usuarios", "from UsuarioEntity e where e.empresaId = :tenant"),
        Map.entry("estoque", "from ItemEstoqueEntity e where e.arquivado = false and e.empresaId = :tenant and e.projetoObraId in (select p.id from ProjetoObraEntity p where p.empresaId = :tenant)"),
        Map.entry("documentos", "from DocumentoProjetoEntity e where e.arquivado = false and e.projetoObraId in (select p.id from ProjetoObraEntity p where p.empresaId = :tenant)"),
        Map.entry("cronograma", "from EtapaCronogramaEntity e where e.projetoObraId in (select p.id from ProjetoObraEntity p where p.empresaId = :tenant)"),
        Map.entry("qualidade", "from OcorrenciaQualidadeEntity e where e.projetoObraId in (select p.id from ProjetoObraEntity p where p.empresaId = :tenant)"),
        Map.entry("equipes", "from EquipeTrabalhoEntity e where e.arquivado = false and e.projetoObraId in (select p.id from ProjetoObraEntity p where p.empresaId = :tenant)"),
        Map.entry("unidades", "from UnidadeImobiliariaEntity e where e.projetoObraId in (select p.id from ProjetoObraEntity p where p.empresaId = :tenant)"),
        Map.entry("contratos", "from ContratoServicoEntity e where e.empresaId = :tenant and e.projetoObraId in (select p.id from ProjetoObraEntity p where p.empresaId = :tenant)"),
        Map.entry("cotacoes", "from CotacaoB2BEntity e where e.empresaId = :tenant"),
        Map.entry("compras", "from RequisicaoCompraEntity e where e.empresaId = :tenant"),
        Map.entry("coberturas", "from CoberturaGarantiaEntity e where e.empresaId = :tenant"),
        Map.entry("ordens", "from SolicitacaoServicoEntity e where e.contratoServicoId in (select c.id from ContratoServicoEntity c where c.empresaId = :tenant)"),
        Map.entry("garantias", "from GarantiaPosVendaEntity e where e.unidadeImobiliariaId in (select u.id from UnidadeImobiliariaEntity u where u.projetoObraId in (select p.id from ProjetoObraEntity p where p.empresaId = :tenant))")
    );
    private static final Map<String, List<String>> FIELDS = Map.ofEntries(
        Map.entry("fornecedores", List.of("razaoSocial","cnpj","categoriaFornecimento","statusHomologacao")),
        Map.entry("movimentacoes", List.of("itemEstoqueId","tipoMovimentacao","quantidade","valorTotal","ordemServicoId","dataMovimentacao")),
        Map.entry("consumos", List.of("ordemServicoId","itemEstoqueId","quantidadeUtilizada","custoTotalInsumo","dataConsumo")),
        Map.entry("usuarios", List.of("nome","email","perfil","ativo")),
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
        Map.entry("garantias", List.of("codigoChamado","descricaoDefeito","categoriaDefeito","statusChamado","dataAbertura","situacaoCobertura","vistoriaEm","ordemServicoId"))
    );

    private final EntityManager em;

    @Override
    @Transactional(readOnly = true)
    public Page listar(long empresaId, String recurso, int pagina, int tamanho) {
        String query = QUERIES.get(recurso);
        List<String> fields = FIELDS.get(recurso);
        if (query == null || fields == null) throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        int offset = Math.multiplyExact(pagina, tamanho);
        var rows = em.createQuery("select e " + query + " order by e.id desc", Object.class)
                .setParameter("tenant", empresaId).setFirstResult(offset).setMaxResults(tamanho).getResultList();
        Long total = em.createQuery("select count(e) " + query, Long.class)
                .setParameter("tenant", empresaId).getSingleResult();
        List<Map<String, Object>> items = rows.stream().map(row -> {
            var bean = new BeanWrapperImpl(row);
            Map<String, Object> projected = new LinkedHashMap<>();
            projected.put("id", bean.getPropertyValue("id"));
            for (String field : fields) projected.put(field, bean.getPropertyValue(field));
            return projected;
        }).toList();
        return new Page(items, total, pagina, tamanho);
    }
}
