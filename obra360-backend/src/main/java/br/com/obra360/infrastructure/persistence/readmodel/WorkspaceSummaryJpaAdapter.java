package br.com.obra360.infrastructure.persistence.readmodel;

import br.com.obra360.application.model.ResumoOperacionalWorkspace;
import br.com.obra360.application.port.out.WorkspaceSummaryReadPort;
import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.time.OffsetDateTime;

@Repository
public class WorkspaceSummaryJpaAdapter implements WorkspaceSummaryReadPort {
    private final EntityManager entityManager;

    public WorkspaceSummaryJpaAdapter(EntityManager entityManager) {
        this.entityManager = entityManager;
    }

    @Override
    @Transactional(readOnly = true)
    public ResumoOperacionalWorkspace consultar(long empresaId) {
        String orders = WorkspaceResourceQueries.QUERIES.get("ordens");
        long open = entityManager.createQuery("select count(e) " + orders +
            " and e.statusOs in ('ABERTO','EM_ANDAMENTO')", Long.class)
            .setParameter("tenant", empresaId).getSingleResult();
        long late = entityManager.createQuery("select count(e) " + orders +
            " and e.statusOs in ('ABERTO','EM_ANDAMENTO') and e.dataLimiteSla<:now", Long.class)
            .setParameter("tenant", empresaId).setParameter("now", OffsetDateTime.now()).getSingleResult();
        long lowStock = entityManager.createQuery("select count(e) " + WorkspaceResourceQueries.QUERIES.get("estoque") +
            " and e.quantidadeAtual<e.estoqueMinimo", Long.class)
            .setParameter("tenant", empresaId).getSingleResult();
        BigDecimal consumedCost = entityManager.createQuery("select coalesce(sum(e.custoTotalInsumo),0) " +
            WorkspaceResourceQueries.QUERIES.get("consumos"), BigDecimal.class)
            .setParameter("tenant", empresaId).getSingleResult();
        return new ResumoOperacionalWorkspace(open, late, lowStock, consumedCost);
    }
}
