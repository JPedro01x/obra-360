package br.com.obra360.architecture;

import org.junit.jupiter.api.Test;
import java.nio.file.Files;
import java.nio.file.Path;
import static org.junit.jupiter.api.Assertions.*;

class WorkspaceOverviewArchitectureBoundaryTest {
    @Test void controllerDelegaResumoEListaDeEngenheiros() throws Exception {
        Path root = Path.of("src/main/java/br/com/obra360");
        String controller = Files.readString(root.resolve("infrastructure/web/controller/WorkspaceController.java"));
        assertTrue(controller.contains("ConsultarWorkspaceOverview overview"));
        assertTrue(controller.contains("overview.resumo"));
        assertTrue(controller.contains("overview.engenheiros"));
        assertTrue(controller.contains("overview.sessao"));
        assertTrue(controller.contains("ConsultarWorkspaceOptions workspaceOptions"));
        assertTrue(controller.contains("workspaceOptions.buscar"));
        assertTrue(controller.contains("workspaceOptions.propostas"));
        assertTrue(controller.contains("ConsultarDetalhesWorkspace workspaceDetails"));
        assertTrue(controller.contains("workspaceDetails.executar"));
        assertTrue(controller.contains("ListarRegistrosWorkspace workspaceLists"));
        assertTrue(controller.contains("workspaceLists.executar"));

        for (String path : new String[]{"application/usecase/ConsultarWorkspaceOverview.java",
                "application/port/out/WorkspaceOverviewPort.java"}) {
            String source = Files.readString(root.resolve(path));
            assertFalse(source.contains("org.springframework"));
            assertFalse(source.contains("jakarta.persistence"));
            assertFalse(source.contains("domain.entity"));
            assertFalse(source.contains("infrastructure."));
        }
        assertTrue(Files.readString(root.resolve("infrastructure/persistence/adapter/WorkspaceOverviewJpaAdapter.java"))
                .contains("implements WorkspaceOverviewPort"));
        for (String path : new String[]{"application/usecase/ConsultarWorkspaceOptions.java",
                "application/port/out/WorkspaceOptionsPort.java"}) {
            String source = Files.readString(root.resolve(path));
            assertFalse(source.contains("org.springframework"));
            assertFalse(source.contains("jakarta.persistence"));
            assertFalse(source.contains("domain.entity"));
            assertFalse(source.contains("infrastructure."));
        }
        assertTrue(Files.readString(root.resolve("infrastructure/persistence/adapter/WorkspaceOptionsJpaAdapter.java"))
                .contains("implements WorkspaceOptionsPort"));
        for (String path : new String[]{"application/usecase/ConsultarDetalhesWorkspace.java",
                "application/port/out/WorkspaceDetailsPort.java"}) {
            String source = Files.readString(root.resolve(path));
            assertFalse(source.contains("org.springframework"));
            assertFalse(source.contains("jakarta.persistence"));
            assertFalse(source.contains("domain.entity"));
            assertFalse(source.contains("infrastructure."));
        }
        assertTrue(Files.readString(root.resolve("infrastructure/persistence/adapter/WorkspaceDetailsJpaAdapter.java"))
                .contains("implements WorkspaceDetailsPort"));
        for (String path : new String[]{"application/usecase/ListarRegistrosWorkspace.java",
                "application/port/out/WorkspaceListPort.java"}) {
            String source = Files.readString(root.resolve(path));
            assertFalse(source.contains("org.springframework"));
            assertFalse(source.contains("jakarta.persistence"));
            assertFalse(source.contains("domain.entity"));
            assertFalse(source.contains("infrastructure."));
        }
        assertTrue(Files.readString(root.resolve("infrastructure/persistence/adapter/WorkspaceListJpaAdapter.java"))
                .contains("implements WorkspaceListPort"));
    }
}
