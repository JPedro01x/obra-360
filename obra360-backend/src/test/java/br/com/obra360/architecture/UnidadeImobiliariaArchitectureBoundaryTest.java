package br.com.obra360.architecture;

import org.junit.jupiter.api.Test;
import java.nio.file.Files;
import java.nio.file.Path;
import static org.junit.jupiter.api.Assertions.*;

class UnidadeImobiliariaArchitectureBoundaryTest {
    private static final Path MAIN = Path.of("src/main/java/br/com/obra360");

    @Test void leituraDeUnidadesDelegaParaCasoDeUsoSemVazarEntidade() throws Exception {
        String controller = Files.readString(MAIN.resolve("infrastructure/web/controller/UnidadeImobiliariaController.java"));
        assertTrue(controller.contains("listarUnidades.executar(tenant(), projetoId)"));
        assertTrue(controller.contains("cadastrarUnidade.executar(tenant(), unidade.toApplicationModel())"));
        assertTrue(controller.contains("abrirGarantia.executar(tenant(), chamado.toApplicationModel())"));
        assertTrue(controller.contains("listarGarantias.executar(tenant(), unidadeId).stream()"));
        assertTrue(controller.contains("UnidadeImobiliariaResponse.from"));
        assertTrue(controller.contains("GarantiaPosVendaResponse.from"));
        assertTrue(controller.contains("NovaUnidadeImobiliariaRequest"));
        assertTrue(controller.contains("NovaGarantiaPosVendaRequest"));
        assertTrue(controller.contains("CurrentTenantPort"));
        assertFalse(controller.contains("TenantContext"));
        assertFalse(controller.contains("VendasImobiliariasService"));
        assertFalse(controller.contains("domain.entity"));

        String useCase = Files.readString(MAIN.resolve("application/usecase/ListarUnidadesImobiliarias.java"));
        assertFalse(useCase.contains("org.springframework"));
        assertFalse(useCase.contains("jakarta.persistence"));
        assertFalse(useCase.contains("domain.entity"));
    }
}
