package br.com.obra360.architecture;

import org.junit.jupiter.api.Test;
import java.nio.file.Files;
import java.nio.file.Path;
import static org.junit.jupiter.api.Assertions.*;

class EmpresaArchitectureBoundaryTest {
    @Test void companyControllerDelegatesAndRemainsClosedByDefault() throws Exception {
        Path root = Path.of("src/main/java/br/com/obra360");
        String controller = Files.readString(root.resolve("infrastructure/web/controller/EmpresaController.java"));
        assertTrue(controller.contains("@PreAuthorize(\"denyAll()\")"));
        assertTrue(controller.contains("listarEmpresas.executar()"));
        assertTrue(controller.contains("buscarEmpresa.executar(id)"));
        assertTrue(controller.contains("cadastrarEmpresa.executar(empresa)"));
        assertFalse(controller.contains("EmpresaRepository"));
        assertFalse(controller.contains("EmpresaEntity"));
        assertFalse(controller.contains("EntityManager"));

        for (String file : new String[] {"ListarEmpresas.java", "BuscarEmpresa.java", "CadastrarEmpresa.java"}) {
            String useCase = Files.readString(root.resolve("application/usecase").resolve(file));
            assertFalse(useCase.contains("org.springframework"));
            assertFalse(useCase.contains("jakarta.persistence"));
            assertFalse(useCase.contains("domain.entity"));
            assertFalse(useCase.contains("infrastructure."));
        }
        assertFalse(Files.exists(root.resolve("domain/repository/EmpresaRepository.java")));
    }
}
