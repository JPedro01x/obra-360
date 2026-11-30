package br.com.obra360.application.service;

import br.com.obra360.domain.entity.LogAuditoriaEntity;
import br.com.obra360.domain.repository.LogAuditoriaRepository;
import com.mongodb.client.MongoClients;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.data.domain.PageRequest;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

@EnabledIfEnvironmentVariable(named = "OBRA360_TEST_AUDIT_MONGODB_URI", matches = ".+")
class HistoricoAtividadesMongoIntegrationTest {
    @Test
    void projectsEventsWithoutDuplicatesAndFiltersByTenantAndDate() {
        String uri = System.getenv("OBRA360_TEST_AUDIT_MONGODB_URI");
        String database = "obra360_audit_test_" + UUID.randomUUID().toString().replace("-", "");
        var repository = mock(LogAuditoriaRepository.class);
        var time = OffsetDateTime.parse("2026-11-30T17:32:00Z");
        var stock = LogAuditoriaEntity.builder().id(1L).empresaId(11L).entidadeId(101L)
            .acao("MOVIMENTAR_ENTRADA").entidadeAfetada("movimentacao_estoque").dataHora(time)
            .detalhesJson("{\"quantidade\":3,\"token\":\"privado\"}").build();
        var otherTenant = LogAuditoriaEntity.builder().id(2L).empresaId(22L).entidadeId(202L)
            .acao("PUBLICAR_PLANTA").entidadeAfetada("modelo_obra").dataHora(time).build();
        when(repository.findByProjetadoMongodbFalseAndEmpresaIdIsNotNullOrderById(PageRequest.of(0, 250)))
            .thenReturn(List.of(stock, otherTenant));
        var service = new HistoricoAtividadesService(mock(EntityManager.class), repository, uri, database);
        try (var client = MongoClients.create(uri)) {
            var mongo = client.getDatabase(database);
            try {
                service.synchronize();
                service.synchronize();
                verify(repository, times(2)).marcarProjetados(List.of(1L, 2L));
                var result = service.list(11L, new HistoricoAtividadesService.Filter(
                    null, "MOVIMENTAR_ENTRADA", time.minusSeconds(1), time.plusSeconds(1)), 0, 25);
                assertThat(result.get("total")).isEqualTo(1L);
                assertThat(result.get("items")).isEqualTo(List.of(new HistoricoAtividadesService.Activity(
                    1L, null, "Sistema", "MOVIMENTAR_ENTRADA", "movimentacao_estoque", 101L,
                    time.toInstant(), "Quantidade 3")));
                var all = new HistoricoAtividadesService.Filter(null, null, null, null);
                assertThat(service.list(11L, all, 0, 25).get("total")).isEqualTo(1L);
                var collection = mongo.getCollection("historico_atividades");
                assertThat(collection.countDocuments()).isEqualTo(2L);
                assertThat(collection.find().first().toJson()).doesNotContain("token", "privado");
            } finally {
                mongo.drop();
            }
        } finally {
            service.close();
        }
    }
}
