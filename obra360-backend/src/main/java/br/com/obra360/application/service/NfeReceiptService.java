package br.com.obra360.application.service;

import br.com.obra360.application.port.out.NfeReceiptPort;
import br.com.obra360.domain.service.ValidadorSefazDomainService;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public record NfeReceiptService(NfeReceiptPort port, ValidadorSefazDomainService keyValidator) {
    private static final BigDecimal MAX_INVOICE_TOTAL = new BigDecimal("999999999999.99");
    private static final BigDecimal MAX_STOCK_QUANTITY = new BigDecimal("99999999.9999");

    public static final class NotaInvalida extends RuntimeException {
        public NotaInvalida(String message) { super(message); }
    }

    public static final class SaldoExcedido extends RuntimeException {
        public SaldoExcedido(String message) { super(message); }
    }

    public InvoicePage list(Long tenant, int page, int size, String query) {
        return port.list(tenant, page, size, query);
    }

    public InvoiceDetail detail(Long tenant, Long id) {
        return port.detail(tenant, id);
    }

    public InvoiceSummary create(Long tenant, CreateInvoice request, Long actor) {
        if (!keyValidator.validarChaveNfe44Digitos(request.chaveNfe()))
            throw new NotaInvalida("A chave informada não passou na validação matemática do dígito verificador.");
        if (request.dataEmissao().isAfter(LocalDate.now()))
            throw new NotaInvalida("A data de emissão não pode estar no futuro.");
        if (request.itens().isEmpty() || request.itens().size() > 100)
            throw new NotaInvalida("Informe de 1 a 100 itens distintos da nota.");
        return port.create(tenant, request, actor);
    }

    public InvoiceSummary registerStockEntry(Long tenant, Long id, Long actor) {
        return port.registerStockEntry(tenant, id, actor);
    }

    public InvoiceSummary cancelPending(Long tenant, Long id, Long actor, String reason) {
        return port.cancelPending(tenant, id, actor, reason);
    }

    public record Totais(Set<Long> stockIds, BigDecimal total) {}

    public static Totais validarTotais(CreateInvoice request) {
        Set<Long> stockIds = new HashSet<>();
        BigDecimal lineSum = BigDecimal.ZERO.setScale(2);
        for (InvoiceItemInput line : request.itens()) {
            if (!stockIds.add(line.itemEstoqueId()))
                throw new NotaInvalida("Cada material pode aparecer uma única vez; some as quantidades em uma linha.");
            BigDecimal value = line.quantidade().multiply(line.valorUnitario()).setScale(2, RoundingMode.HALF_UP);
            if (value.compareTo(MAX_INVOICE_TOTAL) > 0)
                throw new NotaInvalida("O valor de uma linha excede o limite permitido.");
            lineSum = lineSum.add(value);
            if (lineSum.compareTo(MAX_INVOICE_TOTAL) > 0)
                throw new NotaInvalida("A soma dos itens excede o limite permitido.");
        }
        BigDecimal declaredTotal = request.valorTotal().setScale(2, RoundingMode.UNNECESSARY);
        if (lineSum.compareTo(declaredTotal) != 0)
            throw new NotaInvalida("A soma dos itens não confere com o valor total da nota.");
        return new Totais(Set.copyOf(stockIds), declaredTotal);
    }

    public record Saldo(BigDecimal quantidade, BigDecimal custoMedio) {}

    public static Saldo calcularEntrada(String sku, BigDecimal anterior, BigDecimal custo,
        BigDecimal quantidade, BigDecimal valorTotal) {
        BigDecimal novoSaldo = anterior.add(quantidade);
        if (novoSaldo.compareTo(MAX_STOCK_QUANTITY) > 0)
            throw new SaldoExcedido("A entrada excede o saldo máximo do material " + sku + ".");
        BigDecimal custoAtualizado = novoSaldo.signum() == 0 ? custo
            : anterior.multiply(custo).add(valorTotal).divide(novoSaldo, 2, RoundingMode.HALF_UP);
        return new Saldo(novoSaldo, custoAtualizado);
    }

    public record InvoicePage(List<InvoiceSummary> items, Long total, int page, int size) {}
    public record InvoiceSummary(Long id, String chaveNfe, String numero, String fornecedor, LocalDate dataEmissao,
                                 BigDecimal valorTotal, String status, Long quantidadeItens, OffsetDateTime criadoEm) {}
    public record InvoiceLine(Long itemEstoqueId, String sku, String nome, String unidadeMedida,
                              BigDecimal quantidade, BigDecimal valorUnitario, BigDecimal valorTotal) {}
    public record InvoiceEvent(String tipo, String observacao, String usuario, OffsetDateTime criadoEm) {}
    public record InvoiceDetail(InvoiceSummary documento, List<InvoiceLine> itens, List<InvoiceEvent> eventos) {}
    public record CreateInvoice(String chaveNfe, Long fornecedorId, String numero, LocalDate dataEmissao,
                                BigDecimal valorTotal, List<InvoiceItemInput> itens) {}
    public record InvoiceItemInput(Long itemEstoqueId, BigDecimal quantidade, BigDecimal valorUnitario) {}
}
