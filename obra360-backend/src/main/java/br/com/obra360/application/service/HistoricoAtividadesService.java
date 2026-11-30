package br.com.obra360.application.service;

import br.com.obra360.domain.entity.LogAuditoriaEntity;
import br.com.obra360.domain.repository.LogAuditoriaRepository;
import com.mongodb.ConnectionString;
import com.mongodb.MongoClientSettings;
import com.mongodb.MongoException;
import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoClients;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.model.ReplaceOptions;
import jakarta.annotation.PreDestroy;
import jakarta.persistence.EntityManager;
import org.bson.Document;
import org.bson.conversions.Bson;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.PageRequest;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.*;
import java.util.concurrent.TimeUnit;

import static com.mongodb.client.model.Filters.*;
import static com.mongodb.client.model.Sorts.*;

@Service
public class HistoricoAtividadesService {
    private static final Logger LOGGER = LoggerFactory.getLogger(HistoricoAtividadesService.class);
    private static final Map<String, String> DETAIL_LABELS = Map.of(
        "quantidade", "Quantidade", "materialId", "Material", "revisao", "Revisão", "unidadeId", "Unidade");

    private final EntityManager em;
    private final LogAuditoriaRepository repository;
    private final MongoClient client;
    private final MongoCollection<Document> collection;
    private boolean indexed;
    private boolean syncFailed;

    public HistoricoAtividadesService(EntityManager em, LogAuditoriaRepository repository,
        @Value("${OBRA360_AUDIT_MONGODB_URI:}") String uri,
        @Value("${OBRA360_AUDIT_MONGODB_DATABASE:obra360}") String database) {
        this.em = em;
        this.repository = repository;
        this.client = uri.isBlank() ? null : MongoClients.create(MongoClientSettings.builder()
            .applyConnectionString(new ConnectionString(uri))
            .applyToClusterSettings(settings -> settings.serverSelectionTimeout(2, TimeUnit.SECONDS))
            .applyToSocketSettings(settings -> settings.readTimeout(3, TimeUnit.SECONDS))
            .build());
        this.collection = client == null ? null : client.getDatabase(database).getCollection("historico_atividades");
    }

    public record Filter(Long usuarioId, String acao, OffsetDateTime inicio, OffsetDateTime fim) {}

    public record Activity(Long id, Long usuarioId, String usuarioNome, String acao,
        String entidadeAfetada, Long entidadeId, Instant dataHora, String detalhes) {}

    private record Event(Long id, Long usuarioId, String acao, String entidade, Long entidadeId,
        Instant instante, Document detalhes) {}

    @PreDestroy
    void close() {
        if (client != null) client.close();
    }

    @Scheduled(fixedDelayString = "${obra360.audit.poll-ms:3000}")
    void synchronize() {
        if (collection == null) return;
        try {
            if (!indexed) {
                collection.createIndex(orderBy(ascending("empresaId"), descending("dataHora", "_id")));
                collection.createIndex(orderBy(ascending("empresaId", "usuarioId"), descending("dataHora", "_id")));
                collection.createIndex(orderBy(ascending("empresaId", "acao"), descending("dataHora", "_id")));
                indexed = true;
            }
            var batch = repository.findByProjetadoMongodbFalseAndEmpresaIdIsNotNullOrderById(PageRequest.of(0, 250));
            if (!batch.isEmpty()) {
                var writes = batch.stream().map(row -> new com.mongodb.client.model.ReplaceOneModel<Document>(
                    eq("_id", row.getId()), document(row), new ReplaceOptions().upsert(true))).toList();
                if (collection.bulkWrite(writes).wasAcknowledged()) {
                    repository.marcarProjetados(batch.stream().map(LogAuditoriaEntity::getId).toList());
                }
            }
            if (syncFailed) LOGGER.info("Sincronização de auditoria com MongoDB retomada.");
            syncFailed = false;
        } catch (MongoException ex) {
            if (!syncFailed) LOGGER.warn("Sincronização de auditoria com MongoDB indisponível. Novas tentativas serão feitas.");
            syncFailed = true;
        }
    }

    @Transactional(readOnly = true)
    public Map<String, Object> list(Long tenant, Filter filter, int page, int size) {
        if (collection != null) {
            try {
                return mongoPage(tenant, filter, page, size);
            } catch (MongoException ex) {
                return sqlPage(tenant, filter, page, size);
            }
        }
        return sqlPage(tenant, filter, page, size);
    }

    private Map<String, Object> mongoPage(Long tenant, Filter filter, int page, int size) {
        List<Bson> conditions = new ArrayList<>();
        conditions.add(eq("empresaId", tenant));
        if (filter.usuarioId() != null) conditions.add(eq("usuarioId", filter.usuarioId()));
        if (filter.acao() != null) conditions.add(eq("acao", filter.acao()));
        if (filter.inicio() != null) conditions.add(gte("dataHora", Date.from(filter.inicio().toInstant())));
        if (filter.fim() != null) conditions.add(lt("dataHora", Date.from(filter.fim().toInstant())));
        Bson query = and(conditions);
        var rows = collection.find(query).sort(descending("dataHora", "_id")).skip(page * size)
            .limit(size).map(HistoricoAtividadesService::event).into(new ArrayList<>());
        return response(tenant, rows, collection.countDocuments(query), page, size);
    }

    private Map<String, Object> sqlPage(Long tenant, Filter filter, int page, int size) {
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
            .map(HistoricoAtividadesService::event).toList();
        return response(tenant, rows, count.getSingleResult(), page, size);
    }

    private Map<String, Object> response(Long tenant, List<Event> rows, long total, int page, int size) {
        var userIds = rows.stream().map(Event::usuarioId).filter(Objects::nonNull).distinct().toList();
        Map<Long, String> names = new HashMap<>();
        if (!userIds.isEmpty()) {
            em.createQuery("select u.id, u.nome from UsuarioEntity u where u.empresaId = :tenant and u.id in :ids", Object[].class)
                .setParameter("tenant", tenant).setParameter("ids", userIds).getResultList()
                .forEach(user -> names.put((Long) user[0], (String) user[1]));
        }
        var activities = rows.stream().map(row -> new Activity(row.id(), row.usuarioId(),
            row.usuarioId() == null ? "Sistema" : names.getOrDefault(row.usuarioId(), "Usuário #" + row.usuarioId()),
            row.acao(), row.entidade(), row.entidadeId(), row.instante(),
            row.detalhes().entrySet().stream().map(entry -> DETAIL_LABELS.get(entry.getKey()) + " " + entry.getValue())
                .collect(java.util.stream.Collectors.joining(" · ")))).toList();
        return Map.of("items", activities, "total", total, "page", page, "size", size);
    }

    private static Document document(LogAuditoriaEntity row) {
        return new Document("_id", row.getId()).append("empresaId", row.getEmpresaId())
            .append("usuarioId", row.getUsuarioId()).append("acao", row.getAcao())
            .append("entidadeAfetada", row.getEntidadeAfetada()).append("entidadeId", row.getEntidadeId())
            .append("dataHora", Date.from(row.getDataHora().toInstant())).append("detalhes", safeDetails(row));
    }

    private static Event event(Document row) {
        return new Event(row.getLong("_id"), row.getLong("usuarioId"), row.getString("acao"),
            row.getString("entidadeAfetada"), row.getLong("entidadeId"), row.getDate("dataHora").toInstant(),
            row.get("detalhes", Document.class));
    }

    private static Event event(LogAuditoriaEntity row) {
        return new Event(row.getId(), row.getUsuarioId(), row.getAcao(), row.getEntidadeAfetada(),
            row.getEntidadeId(), row.getDataHora().toInstant(), safeDetails(row));
    }

    private static Document safeDetails(LogAuditoriaEntity row) {
        Document safe = new Document();
        if (row.getDetalhesJson() == null) return safe;
        try {
            Document details = Document.parse(row.getDetalhesJson());
            details.forEach((field, value) -> {
                if (DETAIL_LABELS.containsKey(field) && value instanceof Number) safe.put(field, value);
            });
        } catch (org.bson.json.JsonParseException ignored) {
            // Earlier records may contain free-form details.
        }
        return safe;
    }
}
