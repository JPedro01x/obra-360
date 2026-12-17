package br.com.obra360.infrastructure.persistence.readmodel;

import br.com.obra360.application.model.WorkspaceRecordsPage;
import br.com.obra360.application.model.WorkspaceRecord;
import br.com.obra360.application.port.out.WorkspaceRecordsReadPort;
import jakarta.persistence.EntityManager;
import org.springframework.beans.BeanWrapperImpl;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Repository
public class WorkspaceRecordsJpaAdapter implements WorkspaceRecordsReadPort {
    private final EntityManager entityManager;

    public WorkspaceRecordsJpaAdapter(EntityManager entityManager) {
        this.entityManager = entityManager;
    }

    @Override
    @Transactional(readOnly = true)
    public WorkspaceRecordsPage listar(long empresaId, String recurso, int pagina, int tamanho) {
        String query = WorkspaceResourceQueries.QUERIES.get(recurso);
        List<String> fields = WorkspaceResourceQueries.LIST_FIELDS.get(recurso);
        if (query == null) throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        if (fields == null) throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR,
            "Projeção da listagem não configurada.");

        List<?> rows = entityManager.createQuery("select e " + query + " order by e.id desc")
            .setParameter("tenant", empresaId).setFirstResult(pagina * tamanho).setMaxResults(tamanho).getResultList();
        long total = entityManager.createQuery("select count(e) " + query, Long.class)
            .setParameter("tenant", empresaId).getSingleResult();
        List<WorkspaceRecord> items = rows.stream().map(row -> {
            var bean = new BeanWrapperImpl(row);
            Map<String, Object> attributes = new LinkedHashMap<>();
            for (String field : fields) attributes.put(field, bean.getPropertyValue(field));
            return new WorkspaceRecord((Long) bean.getPropertyValue("id"), attributes);
        }).toList();
        return new WorkspaceRecordsPage(items, total, pagina, tamanho);
    }
}
