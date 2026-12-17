package br.com.obra360.architecture;

import org.junit.jupiter.api.Test;
import java.nio.file.Files;
import java.nio.file.Path;
import static org.junit.jupiter.api.Assertions.*;

class PreparacaoTrabalhistaArchitectureBoundaryTest {
    @Test void controllerAndUseCasesRespectDependencyDirectionAndRoleBoundary() throws Exception {
        Path root = Path.of("src/main/java/br/com/obra360");
        String controller = Files.readString(root.resolve("infrastructure/web/controller/PreparacaoTrabalhistaController.java"));
        assertTrue(controller.contains("@PreAuthorize(\"hasAnyRole('SUPER_ADMIN','RH')\")"));
        assertTrue(controller.contains("consultarPreparacaoTrabalhista.executar()"));
        assertTrue(controller.contains("exportarFolhaParaContabilidade.executar(folhaId, actor)"));
        assertFalse(controller.contains("EntityManager"));
        assertFalse(controller.contains("RhFolhaEntity"));
        assertFalse(controller.contains("OperacaoService"));
        for (String file : new String[] {"ConsultarPreparacaoTrabalhista.java", "ExportarFolhaParaContabilidade.java", "PreparacaoTrabalhistaException.java"}) {
            String source = Files.readString(root.resolve("application/usecase").resolve(file));
            assertFalse(source.contains("org.springframework"));
            assertFalse(source.contains("jakarta.persistence"));
            assertFalse(source.contains("domain.entity"));
            assertFalse(source.contains("infrastructure."));
        }
    }
}
