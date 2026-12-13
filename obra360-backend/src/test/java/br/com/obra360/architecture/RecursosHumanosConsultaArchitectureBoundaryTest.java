package br.com.obra360.architecture;

import org.junit.jupiter.api.Test;
import java.nio.file.Files;
import java.nio.file.Path;
import static org.junit.jupiter.api.Assertions.*;

class RecursosHumanosConsultaArchitectureBoundaryTest {
    @Test void consultasDeRhPassamPelaAplicacaoEPorta() throws Exception {
        Path root = Path.of("src/main/java/br/com/obra360");
        String controller = Files.readString(root.resolve("infrastructure/web/controller/RecursosHumanosController.java"));
        assertTrue(controller.contains("ConsultarRecursosHumanos consultas"));
        assertTrue(controller.contains("consultas.listar"));
        assertTrue(controller.contains("consultas.detalhes"));
        assertTrue(controller.contains("consultas.opcoes"));
        assertTrue(controller.contains("consultas.resumo"));

        for (String path : new String[]{
                "application/usecase/ConsultarRecursosHumanos.java",
                "application/port/out/RecursosHumanosConsultaPort.java"}) {
            String source = Files.readString(root.resolve(path));
            assertFalse(source.contains("org.springframework"));
            assertFalse(source.contains("jakarta.persistence"));
            assertFalse(source.contains("domain.entity"));
            assertFalse(source.contains("infrastructure."));
        }
        assertTrue(Files.readString(root.resolve("infrastructure/persistence/adapter/RecursosHumanosConsultaJpaAdapter.java"))
                .contains("implements RecursosHumanosConsultaPort"));
    }
}
