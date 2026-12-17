package br.com.obra360.infrastructure.persistence.audit;

import br.com.obra360.application.model.WorkspaceAuditFilter;
import br.com.obra360.application.model.WorkspaceAuditActivity;
import br.com.obra360.application.model.WorkspaceAuditPage;
import br.com.obra360.application.port.out.WorkspaceAuditReadPort;
import br.com.obra360.domain.entity.LogAuditoriaEntity;

import com.mongodb.MongoException;
import com.mongodb.client.MongoCollection;
import jakarta.persistence.EntityManager;
import org.bson.Document;
import org.bson.conversions.Bson;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.*;

import static com.mongodb.client.model.Filters.*;
import static com.mongodb.client.model.Sorts.*;

@Service
public class HistoricoAtividadesAdapter implements WorkspaceAuditReadPort {
    private static final Map<String, String> DETAIL_LABELS = Map.of(
        "quantidade", "Quantidade", "materialId", "Material", "revisao", "Revisão", "unidadeId", "Unidade");

    private final EntityManager em;
    private final MongoCollection<Document> collection;

    public HistoricoAtividadesAdapter(EntityManager em, AuditMongoStore mongoStore) {
        this.em = em;
        this.collection = mongoStore.collection();
    }

    private record Event(Long id, Long usuarioId, String acao, String entidade, Long entidadeId,
        Instant instante, Document detalhes) {}

    @Transactional(readOnly = true)
    @Override
    public WorkspaceAuditPage listar(long tenant, WorkspaceAuditFilter filter, int page, int size) {
        if (collection != null) {
            try {
                return mongoPage(tenant, filter, page, size);
            } catch (MongoException ex) {
                return sqlPage(tenant, filter, page, size);
            }
        }
        return sqlPage(tenant, filter, page, size);
    }

    private WorkspaceAuditPage mongoPage(Long tenant, WorkspaceAuditFilter filter, int page, int size) {
        List<Bson> conditions = new ArrayList<>();
        conditions.add(eq("empresaId", tenant));
        if (filter.usuarioId() != null) conditions.add(eq("usuarioId", filter.usuarioId()));
        if (filter.acao() != null) conditions.add(eq("acao", filter.acao()));
        if (filter.inicio() != null) conditions.add(gte("dataHora", Date.from(filter.inicio().toInstant())));
        if (filter.fim() != null) conditions.add(lt("dataHora", Date.from(filter.fim().toInstant())));
        Bson query = and(conditions);
        var rows = collection.find(query).sort(descending("dataHora", "_id")).skip(page * size)
            .limit(size).map(HistoricoAtividadesAdapter::event).into(new ArrayList<>());
        return response(tenant, rows, collection.countDocuments(query), page, size);
    }

    private WorkspaceAuditPage sqlPage(Long tenant, WorkspaceAuditFilter filter, int page, int size) {
        StringBuilder query = new StringBuilder(" from LogAuditoriaEntity e where e.empresaId = :tenant");
        Map<String, Object> params = new HashMap<>();
        params.put("tenant", tenant);
        if (filter.usuarioId() != null) {
            query.append(" and e.usuarioId = :usuario");
            params.put("usuario", filter.usuarioId());
        }
        if (filter.acao() != null) {
            query.append(" and e.acao = :acao");
            params.put("acao", filter.acao());
        }
        if (filter.inicio() != null) {
            query.append(" and e.dataHora >= :inicio");
            params.put("inicio", filter.inicio());
        }
        if (filter.fim() != null) {
            query.append(" and e.dataHora < :fim");
            params.put("fim", filter.fim());
        }
        var list = em.createQuery("select e" + query + " order by e.dataHora desc, e.id desc", LogAuditoriaEntity.class);
        var count = em.createQuery("select count(e)" + query, Long.class);
        params.forEach(list::setParameter);
        params.forEach(count::setParameter);
        var rows = list.setFirstResult(page * size).setMaxResults(size).getResultList().stream()
            .map(HistoricoAtividadesAdapter::event).toList();
        return response(tenant, rows, count.getSingleResult(), page, size);
    }

    private WorkspaceAuditPage response(Long tenant, List<Event> rows, long total, int page, int size) {
        var userIds = rows.stream().map(Event::usuarioId).filter(Objects::nonNull).distinct().toList();
        Map<Long, String> names = new HashMap<>();
        if (!userIds.isEmpty()) {
            em.createQuery("select u.id, u.nome from UsuarioEntity u where u.empresaId = :tenant and u.id in :ids", Object[].class)
                .setParameter("tenant", tenant).setParameter("ids", userIds).getResultList()
                .forEach(user -> names.put((Long) user[0], (String) user[1]));
        }
        var activities = rows.stream().map(row -> new WorkspaceAuditActivity(row.id(), row.usuarioId(),
            row.usuarioId() == null ? "Sistema" : names.getOrDefault(row.usuarioId(), "Usuário #" + row.usuarioId()),
            row.acao(), row.entidade(), row.entidadeId(), row.instante(),
            row.detalhes().entrySet().stream().map(entry -> DETAIL_LABELS.get(entry.getKey()) + " " + entry.getValue())
                .collect(java.util.stream.Collectors.joining(" · ")))).toList();
        return new WorkspaceAuditPage(activities, total, page, size);
    }

    private static Event event(Document row) {
        return new Event(row.getLong("_id"), row.getLong("usuarioId"), row.getString("acao"),
            row.getString("entidadeAfetada"), row.getLong("entidadeId"), row.getDate("dataHora").toInstant(),
            row.get("detalhes", Document.class));
    }

    private static Event event(LogAuditoriaEntity row) {
        Document safe = new Document();
        if (row.getDetalhesJson() != null) {
            try {
                Document details = Document.parse(row.getDetalhesJson());
                details.forEach((field, value) -> {
                    if (DETAIL_LABELS.containsKey(field) && value instanceof Number) safe.put(field, value);
                });
            } catch (org.bson.json.JsonParseException ignored) {
                // Earlier records may contain free-form details.
            }
        }
        return new Event(row.getId(), row.getUsuarioId(), row.getAcao(), row.getEntidadeAfetada(),
            row.getEntidadeId(), row.getDataHora().toInstant(), safe);
    }

}
