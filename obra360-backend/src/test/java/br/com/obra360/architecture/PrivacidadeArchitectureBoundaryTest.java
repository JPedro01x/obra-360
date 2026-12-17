package br.com.obra360.architecture;

import org.junit.jupiter.api.Test;
import java.nio.file.Files;
import java.nio.file.Path;
import static org.junit.jupiter.api.Assertions.*;

class PrivacidadeArchitectureBoundaryTest {
    @Test void controllerDelegatesAndUseCasesDoNotDependOnInfrastructure() throws Exception {
        Path root = Path.of("src/main/java/br/com/obra360");
        String controller = Files.readString(root.resolve("infrastructure/web/controller/PrivacidadeController.java"));
        assertFalse(controller.contains("EntityManager"));
        assertFalse(controller.contains("AceiteTermosEntity"));
        assertTrue(controller.contains("consultarInformacoesPrivacidade.executar()"));
        assertTrue(controller.contains("consultarPreferenciasPrivacidade.executar(id)"));
        assertTrue(controller.contains("salvarPreferenciasPrivacidade.executar(id, decision)"));
        for (String file : new String[] {"ConsultarInformacoesPrivacidade.java", "ConsultarPreferenciasPrivacidade.java", "SalvarPreferenciasPrivacidade.java", "PrivacidadeException.java"}) {
            String source = Files.readString(root.resolve("application/usecase").resolve(file));
            assertFalse(source.contains("org.springframework"));
            assertFalse(source.contains("jakarta.persistence"));
            assertFalse(source.contains("domain.entity"));
            assertFalse(source.contains("infrastructure."));
        }
    }
}
