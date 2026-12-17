package br.com.obra360.architecture;

import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class NotificacoesCleanArchitectureTest {
    private static final Path ROOT = Path.of("src/main/java/br/com/obra360");

    @Test
    void notificationControllerDelegatesAndDoesNotKnowPersistenceDetails() throws Exception {
        String controller = Files.readString(ROOT.resolve(
                "infrastructure/web/controller/NotificacoesController.java"));

        assertFalse(controller.contains("EntityManager"));
        assertFalse(controller.contains("NotificacaoEntity"));
        assertTrue(controller.contains("TenantContext.getCurrentTenant()"));
        assertTrue(controller.contains("listarNotificacoes.execute("));
        assertTrue(controller.contains("marcarNotificacaoComoLida.execute("));
        assertTrue(Files.exists(ROOT.resolve("application/usecase/ListarNotificacoes.java")));
        assertTrue(Files.exists(ROOT.resolve("application/usecase/MarcarNotificacaoComoLida.java")));
        assertTrue(Files.exists(ROOT.resolve("infrastructure/persistence/adapter/NotificacoesJpaAdapter.java")));
        assertTrue(Files.exists(ROOT.resolve("infrastructure/persistence/entity/NotificacaoEntity.java")));
        assertFalse(Files.exists(ROOT.resolve("domain/entity/NotificacaoEntity.java")),
                "JPA persistence mapping must not live in the domain package");
    }

    @Test
    void notificationUseCasesAndPortsDoNotDependOnFrameworkOrPersistence() throws Exception {
        for (String relative : new String[] {
                "application/usecase/ListarNotificacoes.java",
                "application/usecase/MarcarNotificacaoComoLida.java",
                "application/port/out/NotificacoesPort.java",
                "application/model/NotificacaoResumo.java",
                "application/model/PaginaNotificacoes.java"
        }) {
            Path file = ROOT.resolve(relative);
            assertTrue(Files.exists(file), "missing clean architecture boundary: " + relative);
            String source = Files.readString(file);
            assertFalse(source.contains("org.springframework"), relative);
            assertFalse(source.contains("jakarta.persistence"), relative);
            assertFalse(source.contains("EntityManager"), relative);
            assertFalse(source.contains("NotificacaoEntity"), relative);
        }
    }
}
