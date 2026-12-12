package br.com.obra360.application.service;

import br.com.obra360.application.port.out.ComprasPort;
import br.com.obra360.application.port.out.ComprasPort.Compra;
import br.com.obra360.application.port.out.ComprasPort.Cotacao;
import br.com.obra360.application.port.out.FinanceiroComprasPort;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.math.RoundingMode;
import java.time.OffsetDateTime;
import java.util.Set;
import java.util.UUID;

public record ComprasService(ComprasPort port, FinanceiroComprasPort finance) {
    private static final Set<String> GESTAO = Set.of("SUPER_ADMIN", "GERENTE_OBRA", "INCORPORADOR");
    private static final Set<String> FINANCEIRO = Set.of("SUPER_ADMIN", "FINANCEIRO");
    private static final Set<String> ENCERRADAS = Set.of("RECEBIDO", "CANCELADO");
    private static final BigDecimal MAX_CUSTO_MEDIO = new BigDecimal("9999999999.99");

    public enum Codigo { INVALIDO, NAO_ENCONTRADO, PROIBIDO, CONFLITO }
    public static final class Falha extends RuntimeException {
        private final Codigo codigo;
        public Falha(Codigo codigo, String mensagem) {
            super(mensagem);
            this.codigo = codigo;
        }
        public Codigo codigo() { return codigo; }
    }

    public Compra create(Long empresa, Long itemId, BigDecimal quantity, String reason, Long actor) {
        return port.emTransacao(empresa, tx -> {
            var item = tx.bloquearMaterial(itemId);
            var compra = tx.criar(itemId, quantity, reason.trim(), actor, OffsetDateTime.now());
            tx.auditar("CRIAR_REQUISICAO", compra.id(), actor, null);
            tx.notificar(compra, actor, "criada", "Nova requisição de compra para " + item.nome()
                + " no projeto " + tx.nomeProjeto(item.projetoId()) + ".");
            return compra;
        });
    }

    public Cotacao proposal(Long empresa, Long id, Long supplierId, BigDecimal total, int days, Long actor) {
        return port.emTransacao(empresa, tx -> {
            exigirStatus(tx.compra(id).dados(), "COTACAO");
            if (!tx.fornecedorDaEmpresa(supplierId)) throw naoEncontrado();
            if (tx.propostaExiste(id, supplierId)) throw conflito("Este fornecedor já tem proposta nesta requisição.");
            String codigo = "CP-" + UUID.randomUUID().toString().replace("-", "").substring(0, 24);
            var proposta = tx.criarProposta(id, supplierId, codigo, total, days);
            tx.auditar("COTAR_COMPRA", id, actor, null);
            return proposta;
        });
    }

    public Compra select(Long empresa, Long id, Long quoteId, Long actor) {
        return port.emTransacao(empresa, tx -> {
            var acesso = tx.compra(id);
            exigirStatus(acesso.dados(), "COTACAO");
            if (tx.proposta(id, quoteId) == null) throw naoEncontrado();
            acesso.selecionar(quoteId);
            var compra = acesso.dados();
            tx.auditar("SELECIONAR_PROPOSTA", id, actor, null);
            tx.notificar(compra, actor, "APROVACAO", "Requisição de compra " + id + " aguarda aprovação.");
            return compra;
        });
    }

    public Compra approve(Long empresa, Long id, String level, Long actor) {
        return port.emTransacao(empresa, tx -> {
            var acesso = tx.compra(id);
            var compra = acesso.dados();
            exigirStatus(compra, "APROVACAO");
            String perfil = tx.perfil(actor);
            Set<String> roles = switch (level) {
                case "GESTAO" -> GESTAO;
                case "FINANCEIRO" -> FINANCEIRO;
                default -> throw new Falha(Codigo.INVALIDO, "Alçada inválida.");
            };
            if (!roles.contains(perfil)) throw new Falha(Codigo.PROIBIDO, "Operação indisponível.");
            Long gestao = compra.aprovadorGestaoId();
            Long financeiro = compra.aprovadorFinanceiroId();
            if (actor.equals(gestao) || actor.equals(financeiro))
                throw conflito("As aprovações devem ser realizadas por duas pessoas distintas.");
            if ("GESTAO".equals(level)) {
                if (gestao != null) throw conflito("Alçada de gestão já aprovada.");
                gestao = actor;
            } else {
                if (financeiro != null) throw conflito("Alçada financeira já aprovada.");
                financeiro = actor;
            }
            String status = gestao != null && financeiro != null ? "APROVADO" : compra.status();
            acesso.aprovar(gestao, financeiro, status);
            var atualizada = acesso.dados();
            tx.auditar("APROVAR_COMPRA_" + level, id, actor,
                "{\"materialId\":" + compra.itemEstoqueId() + ",\"quantidade\":" + compra.quantidade().toPlainString() + "}");
            if ("APROVADO".equals(atualizada.status()))
                tx.notificar(atualizada, actor, "APROVADO", "Requisição de compra " + id + " recebeu as aprovações necessárias.");
            return atualizada;
        });
    }

    public Compra issue(Long empresa, Long id, LocalDate vencimento, Long actor) {
        return port.emTransacao(empresa, tx -> {
            var acesso = tx.compra(id);
            var compra = acesso.dados();
            exigirStatus(compra, "APROVADO");
            if (vencimento == null) throw new Falha(Codigo.INVALIDO, "Informe o vencimento da conta a pagar.");
            var item = tx.bloquearMaterial(compra.itemEstoqueId());
            var proposta = tx.proposta(id, compra.cotacaoSelecionadaId());
            if (proposta == null) throw conflito("A proposta selecionada não está disponível para este pedido.");
            String numero = "PC-" + compra.empresaId() + "-" + id;
            String origem = "REQUISICAO:" + id;
            finance.registrarContaPagar(empresa, item.projetoId(), "Pedido de material " + numero,
                tx.nomeFornecedor(proposta.fornecedorB2bId()), proposta.valorProposta(), vencimento, origem, actor);
            acesso.emitir(numero);
            tx.finalizarPropostas(id, compra.cotacaoSelecionadaId());
            var atualizada = acesso.dados();
            tx.auditar("EMITIR_PEDIDO", id, actor, null);
            tx.notificar(atualizada, actor, "PEDIDO", "Pedido de material " + numero + " emitido.");
            return atualizada;
        });
    }

    public Compra receive(Long empresa, Long id, Long actor) {
        return port.emTransacao(empresa, tx -> {
            var acesso = tx.compra(id);
            var compra = acesso.dados();
            if ("RECEBIDO".equals(compra.status())) return compra;
            exigirStatus(compra, "PEDIDO");
            var item = tx.bloquearMaterial(compra.itemEstoqueId());
            var proposta = tx.proposta(id, compra.cotacaoSelecionadaId());
            if (proposta == null) throw conflito("A proposta selecionada não está disponível para este pedido.");
            BigDecimal saldo = item.saldo().add(compra.quantidade());
            BigDecimal custo = item.saldo().multiply(item.custoMedio()).add(proposta.valorProposta())
                .divide(saldo, 2, RoundingMode.HALF_UP);
            if (custo.compareTo(MAX_CUSTO_MEDIO) > 0) throw conflito("Custo médio excede o limite do material.");
            Long movimento = tx.receberMaterial(item.id(), compra.quantidade(), proposta.valorProposta(), custo,
                UUID.randomUUID().toString(), actor);
            acesso.receber(movimento, OffsetDateTime.now());
            var atualizada = acesso.dados();
            tx.auditar("RECEBER_PEDIDO", id, actor, null);
            tx.notificar(atualizada, actor, "RECEBIDO", "Materiais da requisição " + id + " recebidos e registrados no estoque.");
            return atualizada;
        });
    }

    public Compra cancel(Long empresa, Long id, Long actor) {
        return port.emTransacao(empresa, tx -> {
            var acesso = tx.compra(id);
            var compra = acesso.dados();
            if (ENCERRADAS.contains(compra.status())) throw conflito("Compra recebida ou cancelada não aceita cancelamento.");
            if ("PEDIDO".equals(compra.status()) && !finance.cancelarContaPagar(empresa, "REQUISICAO:" + id, actor))
                throw conflito("A conta a pagar já tem baixa. Estorne ou regularize o financeiro antes de cancelar a compra.");
            tx.finalizarPropostas(id, null);
            acesso.cancelar();
            var atualizada = acesso.dados();
            tx.auditar("CANCELAR_COMPRA", id, actor, null);
            tx.notificar(atualizada, actor, "CANCELADO", "Requisição de compra " + id + " cancelada.");
            return atualizada;
        });
    }

    private static void exigirStatus(Compra compra, String esperado) {
        if (!esperado.equals(compra.status())) throw conflito("Operação indisponível na situação atual da compra.");
    }

    private static Falha conflito(String mensagem) { return new Falha(Codigo.CONFLITO, mensagem); }
    private static Falha naoEncontrado() { return new Falha(Codigo.NAO_ENCONTRADO, "Operação indisponível."); }
}
