package br.com.obra360.architecture;

import org.junit.jupiter.api.Test;
import java.nio.file.Files;
import java.nio.file.Path;
import static org.junit.jupiter.api.Assertions.*;

class ModelosObraConsultaArchitectureBoundaryTest {
    @Test void controllerDelegaListagemEConsultaDoModeloParaAplicacao() throws Exception {
        Path root = Path.of("src/main/java/br/com/obra360");
        String controller = Files.readString(root.resolve("infrastructure/web/controller/ModeladorObraController.java"));
        assertTrue(controller.contains("ConsultarModelosObra consultas"));
        assertTrue(controller.contains("consultas.listar"));
        assertTrue(controller.contains("consultas.detalhes"));

        for (String path : new String[]{"application/usecase/ConsultarModelosObra.java",
                "application/port/out/ModelosObraConsultaPort.java"}) {
            String source = Files.readString(root.resolve(path));
            assertFalse(source.contains("org.springframework"));
            assertFalse(source.contains("jakarta.persistence"));
            assertFalse(source.contains("domain.entity"));
            assertFalse(source.contains("infrastructure."));
        }
        assertTrue(Files.readString(root.resolve("infrastructure/persistence/adapter/ModelosObraConsultaJpaAdapter.java"))
                .contains("implements ModelosObraConsultaPort"));
    }
}
