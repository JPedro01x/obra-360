package br.com.obra360.infrastructure.persistence.adapter;

import br.com.obra360.application.port.out.ComprasPort;
import br.com.obra360.application.service.ComprasService;
import br.com.obra360.application.service.NotificacaoService;
import br.com.obra360.application.service.OperacaoService;
import br.com.obra360.domain.entity.CotacaoB2BEntity;
import br.com.obra360.domain.entity.FornecedorB2BEntity;
import br.com.obra360.domain.entity.ItemEstoqueEntity;
import br.com.obra360.domain.entity.RequisicaoCompraEntity;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.Set;
import java.util.function.Function;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
@RequiredArgsConstructor
public class ComprasJpaAdapter implements ComprasPort {
    private static final Set<String> DESTINATARIOS = Set.of("SUPER_ADMIN", "GERENTE_OBRA", "ENGENHEIRO",
        "ALMOXARIFE", "FINANCEIRO", "INCORPORADOR");
    private final EntityManager em;
    private final OperacaoService operations;
    private final NotificacaoService notifications;

    @Override
    @Transactional
    public <T> T emTransacao(Long empresaId, Function<Operacoes, T> acao) {
        return acao.apply(new OperacoesJpa(empresaId));
    }

    private final class OperacoesJpa implements Operacoes {
        private final Long empresa;

        private OperacoesJpa(Long empresa) { this.empresa = empresa; }

        @Override
        public CompraBloqueada compra(Long id) {
            var row = em.find(RequisicaoCompraEntity.class, id, LockModeType.PESSIMISTIC_WRITE);
            if (row == null || !empresa.equals(row.getEmpresaId()))
                throw new ComprasService.Falha(ComprasService.Codigo.NAO_ENCONTRADO, "Operação indisponível.");
            return new CompraJpa(row);
        }

        @Override
        public Material bloquearMaterial(Long id) {
            var item = operations.stock(id, true);
            return new Material(item.getId(), item.getProjetoObraId(), item.getNome(),
                item.getQuantidadeAtual(), item.getCustoUnitarioMedio());
        }

        @Override
        public Compra criar(Long itemId, BigDecimal quantidade, String justificativa, Long autor, OffsetDateTime data) {
            var row = new RequisicaoCompraEntity();
            row.setEmpresaId(empresa);
            row.setItemEstoqueId(itemId);
            row.setQuantidade(quantidade);
            row.setJustificativa(justificativa);
            row.setSolicitanteId(autor);
            row.setStatus("COTACAO");
            row.setDataCriacao(data);
            em.persist(row);
            return dados(row);
        }

        @Override
        public boolean fornecedorDaEmpresa(Long id) {
            var row = em.find(FornecedorB2BEntity.class, id, LockModeType.PESSIMISTIC_WRITE);
            return row != null && empresa.equals(row.getEmpresaId());
        }

        @Override
        public boolean propostaExiste(Long compraId, Long fornecedorId) {
            return em.createQuery("select count(c) from CotacaoB2BEntity c where c.requisicaoCompraId=:id and c.fornecedorB2bId=:fornecedor", Long.class)
                .setParameter("id", compraId).setParameter("fornecedor", fornecedorId).getSingleResult() > 0;
        }

        @Override
        public Cotacao criarProposta(Long compraId, Long fornecedorId, String codigo, BigDecimal valor, int prazo) {
            var row = CotacaoB2BEntity.builder().empresaId(empresa).requisicaoCompraId(compraId)
                .fornecedorB2bId(fornecedorId).codigoCotacao(codigo).valorProposta(valor)
                .prazoEntregaDias(prazo).statusCotacao("EM_ANALISE").build();
            em.persist(row);
            return dados(row);
        }

        @Override
        public Cotacao proposta(Long compraId, Long propostaId) {
            if (propostaId == null) return null;
            var row = em.find(CotacaoB2BEntity.class, propostaId);
            return row != null && empresa.equals(row.getEmpresaId()) && compraId.equals(row.getRequisicaoCompraId())
                ? dados(row) : null;
        }

        @Override
        public void finalizarPropostas(Long compraId, Long selecionadaId) {
            for (var quote : em.createQuery("select c from CotacaoB2BEntity c where c.requisicaoCompraId=:id and c.empresaId=:empresa", CotacaoB2BEntity.class)
                .setParameter("id", compraId).setParameter("empresa", empresa).getResultList()) {
                quote.setStatusCotacao(quote.getId().equals(selecionadaId) ? "APROVADO" : "REJEITADO");
            }
        }

        @Override public String perfil(Long autor) { return operations.member(autor).getPerfil(); }
        @Override public String nomeProjeto(Long projetoId) { return operations.project(projetoId).getNome(); }
        @Override public String nomeFornecedor(Long fornecedorId) {
            var supplier = em.find(FornecedorB2BEntity.class, fornecedorId);
            if (supplier == null || !empresa.equals(supplier.getEmpresaId()))
                throw new ComprasService.Falha(ComprasService.Codigo.NAO_ENCONTRADO, "Operação indisponível.");
            return supplier.getRazaoSocial();
        }

        @Override
        public Long receberMaterial(Long itemId, BigDecimal quantidade, BigDecimal valor, BigDecimal custoMedio, String chave, Long autor) {
            var movimento = operations.purchaseReceipt(itemId, quantidade, valor, chave, autor);
            em.find(ItemEstoqueEntity.class, itemId).setCustoUnitarioMedio(custoMedio);
            return movimento.getId();
        }

        @Override
        public void auditar(String acao, Long compraId, Long autor, String detalhes) {
            operations.audit(acao, "requisicao_compra", compraId, autor, detalhes);
        }

        @Override
        public void notificar(Compra compra, Long autor, String etapa, String mensagem) {
            var item = operations.stock(compra.itemEstoqueId(), false);
            Long projetoId = item.getProjetoObraId();
            notifications.notifyProject(projetoId, autor, "compra:" + compra.id() + ":" + etapa,
                mensagem + " Projeto: " + nomeProjeto(projetoId) + ".", DESTINATARIOS);
        }
    }

    private record CompraJpa(RequisicaoCompraEntity row) implements CompraBloqueada {
        @Override public Compra dados() { return ComprasJpaAdapter.dados(row); }

        @Override
        public void selecionar(Long cotacaoId) {
            row.setCotacaoSelecionadaId(cotacaoId);
            row.setStatus("APROVACAO");
        }

        @Override
        public void aprovar(Long gestaoId, Long financeiroId, String status) {
            row.setAprovadorGestaoId(gestaoId);
            row.setAprovadorFinanceiroId(financeiroId);
            row.setStatus(status);
        }

        @Override
        public void emitir(String numeroPedido) {
            row.setNumeroPedido(numeroPedido);
            row.setStatus("PEDIDO");
        }

        @Override
        public void receber(Long movimentacaoId, OffsetDateTime dataRecebimento) {
            row.setMovimentacaoId(movimentacaoId);
            row.setStatus("RECEBIDO");
            row.setDataRecebimento(dataRecebimento);
        }

        @Override public void cancelar() { row.setStatus("CANCELADO"); }
    }

    private static Compra dados(RequisicaoCompraEntity row) {
        return new Compra(row.getId(), row.getEmpresaId(), row.getItemEstoqueId(), row.getSolicitanteId(),
            row.getQuantidade(), row.getJustificativa(), row.getStatus(), row.getCotacaoSelecionadaId(),
            row.getAprovadorGestaoId(), row.getAprovadorFinanceiroId(), row.getNumeroPedido(),
            row.getMovimentacaoId(), row.getDataCriacao(), row.getDataRecebimento());
    }

    private static Cotacao dados(CotacaoB2BEntity row) {
        return new Cotacao(row.getId(), row.getEmpresaId(), row.getFornecedorB2bId(), row.getRequisicaoCompraId(),
            row.getCodigoCotacao(), row.getValorProposta(), row.getPrazoEntregaDias(), row.getStatusCotacao(), row.getDataCriacao());
    }
}
