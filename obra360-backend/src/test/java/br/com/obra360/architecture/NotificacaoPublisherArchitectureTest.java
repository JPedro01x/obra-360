package br.com.obra360.architecture;

import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class NotificacaoPublisherArchitectureTest {
    private static final Path ROOT = Path.of("src/main/java/br/com/obra360");

    @Test
    void notificationPublisherUseCaseDependsOnlyOnApplicationContracts() throws Exception {
        Path file = ROOT.resolve("application/usecase/NotificacaoService.java");
        assertTrue(Files.exists(file), "notification publishing use case must exist");
        String code = Files.readString(file);
        assertFalse(code.contains("org.springframework"));
        assertFalse(code.contains("jakarta.persistence"));
        assertFalse(code.contains("EntityManager"));
        assertFalse(code.contains("NotificacaoEntity"));
        assertFalse(code.contains("TenantContext"));
    }
}
