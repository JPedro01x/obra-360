package br.com.obra360.infrastructure.persistence.adapter;

import br.com.obra360.application.exception.ProjetoNaoEncontradoException;
import br.com.obra360.application.model.ResumoFinanceiroProjeto;
import br.com.obra360.application.port.out.ConsultarResumoFinanceiroProjetoPort;
import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.util.List;

@Repository
public class ConsultarResumoFinanceiroProjetoJpaAdapter implements ConsultarResumoFinanceiroProjetoPort {
    private final EntityManager entityManager;

    public ConsultarResumoFinanceiroProjetoJpaAdapter(EntityManager entityManager) {
        this.entityManager = entityManager;
    }

    @Override
    @Transactional(readOnly = true)
    public ResumoFinanceiroProjeto consultar(long empresaId, long projetoId) {
        boolean projetoDaEmpresa = !entityManager.createQuery(
            "select p.id from ProjetoObraEntity p where p.id=:projeto and p.empresaId=:empresa", Long.class)
            .setParameter("projeto", projetoId).setParameter("empresa", empresaId).setMaxResults(1)
            .getResultList().isEmpty();
        if (!projetoDaEmpresa) throw new ProjetoNaoEncontradoException();

        List<BigDecimal> budgets = entityManager.createQuery(
            "select b.valorAprovado from OrcamentoObraEntity b where b.empresaId=:empresa and b.projetoObraId=:projeto and b.situacao='APROVADO'",
            BigDecimal.class).setParameter("empresa", empresaId).setParameter("projeto", projetoId).getResultList();
        BigDecimal approvedBudget = budgets.isEmpty() ? null : budgets.get(0);

        Object[] payables = totals(empresaId, projetoId, "PAGAR");
        Object[] receivables = totals(empresaId, projetoId, "RECEBER");
        BigDecimal expenses = (BigDecimal) payables[0];
        BigDecimal payments = (BigDecimal) payables[1];
        BigDecimal revenue = (BigDecimal) receivables[0];
        BigDecimal receipts = (BigDecimal) receivables[1];
        BigDecimal credits = entityManager.createQuery(
            "select coalesce(sum(t.valor),0) from TituloFinanceiroEntity t where t.empresaId=:empresa and t.projetoObraId=:projeto and t.tipo='RECEBER' and t.categoria='CREDITO_FORNECEDOR' and t.situacao<>'CANCELADO'",
            BigDecimal.class).setParameter("empresa", empresaId).setParameter("projeto", projetoId).getSingleResult();
        BigDecimal netExpenses = expenses.subtract(credits);

        return new ResumoFinanceiroProjeto(approvedBudget, expenses, payments, expenses.subtract(payments),
            revenue, receipts, revenue.subtract(receipts), credits, netExpenses,
            approvedBudget == null ? null : approvedBudget.subtract(netExpenses),
            "Somente títulos e baixas registrados. Não soma novamente compras ou consumo de materiais e não executa transações bancárias.");
    }

    private Object[] totals(long empresaId, long projetoId, String type) {
        return entityManager.createQuery(
            "select coalesce(sum(t.valor),0),coalesce(sum(t.baixado),0) from TituloFinanceiroEntity t where t.empresaId=:empresa and t.projetoObraId=:projeto and t.tipo=:tipo and t.situacao<>'CANCELADO'",
            Object[].class).setParameter("empresa", empresaId).setParameter("projeto", projetoId)
            .setParameter("tipo", type).getSingleResult();
    }
}
