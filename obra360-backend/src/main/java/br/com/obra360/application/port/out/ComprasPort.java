package br.com.obra360.application.port.out;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.function.Function;

public interface ComprasPort {
    record Compra(Long id, Long empresaId, Long itemEstoqueId, Long solicitanteId, BigDecimal quantidade,
        String justificativa, String status, Long cotacaoSelecionadaId, Long aprovadorGestaoId,
        Long aprovadorFinanceiroId, String numeroPedido, Long movimentacaoId, OffsetDateTime dataCriacao,
        OffsetDateTime dataRecebimento) {}

    record Cotacao(Long id, Long empresaId, Long fornecedorB2bId, Long requisicaoCompraId,
        String codigoCotacao, BigDecimal valorProposta, Integer prazoEntregaDias, String statusCotacao,
        OffsetDateTime dataCriacao) {}

    record Material(Long id, Long projetoId, String nome, BigDecimal saldo, BigDecimal custoMedio) {}

    interface CompraBloqueada {
        Compra dados();
        void selecionar(Long cotacaoId);
        void aprovar(Long gestaoId, Long financeiroId, String status);
        void emitir(String numeroPedido);
        void receber(Long movimentacaoId, OffsetDateTime dataRecebimento);
        void cancelar();
    }

    interface Operacoes {
        CompraBloqueada compra(Long id);
        Material bloquearMaterial(Long id);
        Compra criar(Long itemId, BigDecimal quantidade, String justificativa, Long autor, OffsetDateTime data);
        boolean fornecedorDaEmpresa(Long id);
        boolean propostaExiste(Long compraId, Long fornecedorId);
        Cotacao criarProposta(Long compraId, Long fornecedorId, String codigo, BigDecimal valor, int prazo);
        Cotacao proposta(Long compraId, Long propostaId);
        void finalizarPropostas(Long compraId, Long selecionadaId);
        String perfil(Long autor);
        String nomeProjeto(Long projetoId);
        String nomeFornecedor(Long fornecedorId);
        Long receberMaterial(Long itemId, BigDecimal quantidade, BigDecimal valor, BigDecimal custoMedio,
            String chave, Long autor);
        void auditar(String acao, Long compraId, Long autor, String detalhes);
        void notificar(Compra compra, Long autor, String etapa, String mensagem);
    }

    <T> T emTransacao(Long empresaId, Function<Operacoes, T> acao);
}
