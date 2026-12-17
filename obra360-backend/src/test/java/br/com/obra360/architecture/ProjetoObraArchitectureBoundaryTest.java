package br.com.obra360.architecture;

import org.junit.jupiter.api.Test;
import java.nio.file.Files;
import java.nio.file.Path;
import static org.junit.jupiter.api.Assertions.*;

class ProjetoObraArchitectureBoundaryTest {
    @Test void controllerDelegatesWithoutOpeningLegacyRoutes() throws Exception {
        Path root = Path.of("src/main/java/br/com/obra360");
        String controller = Files.readString(root.resolve("infrastructure/web/controller/ProjetoObraController.java"));
        assertTrue(controller.contains("@PreAuthorize(\"denyAll()\")"));
        assertTrue(controller.contains("listarProjetosObra.executar()"));
        assertTrue(controller.contains("listarProjetosObraPorEmpresa.executar(empresaId)"));
        assertTrue(controller.contains("buscarProjetoObra.executar(id)"));
        assertTrue(controller.contains("cadastrarProjetoObra.executar(projeto)"));
        assertFalse(controller.contains("ProjetoObraRepository"));
        assertFalse(controller.contains("ProjetoObraEntity"));

        for (String file : new String[] {"ListarProjetosObra.java", "ListarProjetosObraPorEmpresa.java", "BuscarProjetoObra.java", "CadastrarProjetoObra.java"}) {
            String source = Files.readString(root.resolve("application/usecase").resolve(file));
            assertFalse(source.contains("org.springframework"));
            assertFalse(source.contains("jakarta.persistence"));
            assertFalse(source.contains("domain.entity"));
            assertFalse(source.contains("infrastructure."));
        }
        assertFalse(Files.exists(root.resolve("domain/repository/ProjetoObraRepository.java")));
    }
}
