package br.com.obra360.architecture;

import org.junit.jupiter.api.Test;
import java.nio.file.Files;
import java.nio.file.Path;
import static org.junit.jupiter.api.Assertions.*;

class ContratoServicoArchitectureBoundaryTest {
    private static final Path MAIN = Path.of("src/main/java/br/com/obra360");

    @Test void controllerDelegaSemEntidadeOuRepositorioEPermaneceFechado() throws Exception {
        String controller = Files.readString(MAIN.resolve("infrastructure/web/controller/ContratoServicoController.java"));
        assertTrue(controller.contains("@PreAuthorize(\"denyAll()\")"));
        assertTrue(controller.contains("contratos.listarTodos(tenant())"));
        assertTrue(controller.contains("contratos.listarPorProjeto(tenant(), projetoId)"));
        assertTrue(controller.contains("contratos.cadastrar(tenant(), contrato)"));
        assertFalse(controller.contains("domain.entity"));
        assertFalse(controller.contains("domain.repository"));
        assertFalse(controller.contains("EntityManager"));
        String useCase = Files.readString(MAIN.resolve("application/usecase/GerenciarContratosServico.java"));
        assertFalse(useCase.contains("org.springframework"));
        assertFalse(useCase.contains("jakarta.persistence"));
        assertFalse(useCase.contains("domain.entity"));
    }
}
