package br.com.obra360.infrastructure.persistence.audit;

import br.com.obra360.domain.entity.LogAuditoriaEntity;
import com.mongodb.ConnectionString;
import com.mongodb.MongoClientSettings;
import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoClients;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.model.ReplaceOptions;
import jakarta.annotation.PreDestroy;
import org.bson.Document;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.Date;
import java.util.List;
import java.util.concurrent.TimeUnit;

import static com.mongodb.client.model.Filters.eq;
import static com.mongodb.client.model.Sorts.*;

@Component
public class AuditMongoStore {
    private final MongoClient client;
    private final MongoCollection<Document> collection;
    private boolean indexed;

    public AuditMongoStore(@Value("${OBRA360_AUDIT_MONGODB_URI:}") String uri,
                           @Value("${OBRA360_AUDIT_MONGODB_DATABASE:obra360}") String database) {
        this.client = uri.isBlank() ? null : MongoClients.create(MongoClientSettings.builder()
            .applyConnectionString(new ConnectionString(uri))
            .applyToClusterSettings(settings -> settings.serverSelectionTimeout(2, TimeUnit.SECONDS))
            .applyToSocketSettings(settings -> settings.readTimeout(3, TimeUnit.SECONDS))
            .build());
        this.collection = client == null ? null : client.getDatabase(database).getCollection("historico_atividades");
    }

    public MongoCollection<Document> collection() {
        return collection;
    }

    public boolean sincronizar(List<LogAuditoriaEntity> rows) {
        if (collection == null) return false;
        if (!indexed) {
            collection.createIndex(orderBy(ascending("empresaId"), descending("dataHora", "_id")));
            collection.createIndex(orderBy(ascending("empresaId", "usuarioId"), descending("dataHora", "_id")));
            collection.createIndex(orderBy(ascending("empresaId", "acao"), descending("dataHora", "_id")));
            indexed = true;
        }
        if (rows.isEmpty()) return true;
        var writes = rows.stream().map(row -> new com.mongodb.client.model.ReplaceOneModel<Document>(
            eq("_id", row.getId()), document(row), new ReplaceOptions().upsert(true))).toList();
        return collection.bulkWrite(writes).wasAcknowledged();
    }

    @PreDestroy
    public void close() {
        if (client != null) client.close();
    }

    private static Document document(LogAuditoriaEntity row) {
        return new Document("_id", row.getId()).append("empresaId", row.getEmpresaId())
            .append("usuarioId", row.getUsuarioId()).append("acao", row.getAcao())
            .append("entidadeAfetada", row.getEntidadeAfetada()).append("entidadeId", row.getEntidadeId())
            .append("dataHora", Date.from(row.getDataHora().toInstant())).append("detalhes", safeDetails(row));
    }

    private static Document safeDetails(LogAuditoriaEntity row) {
        Document safe = new Document();
        if (row.getDetalhesJson() == null) return safe;
        try {
            Document details = Document.parse(row.getDetalhesJson());
            details.forEach((field, value) -> {
                if (List.of("quantidade", "materialId", "revisao", "unidadeId").contains(field) && value instanceof Number)
                    safe.put(field, value);
            });
        } catch (org.bson.json.JsonParseException ignored) {
            // Earlier records may contain free-form details.
        }
        return safe;
    }
}
