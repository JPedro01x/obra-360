package br.com.obra360.architecture;

import org.junit.jupiter.api.Test;
import java.nio.file.Files;
import java.nio.file.Path;
import static org.junit.jupiter.api.Assertions.*;

class MensageriaStatusArchitectureBoundaryTest {
    @Test void controllerDelegatesStatusToUseCaseWithoutJpa() throws Exception {
        String source = Files.readString(Path.of("src/main/java/br/com/obra360/infrastructure/web/controller/MensageriaController.java"));
        int start = source.indexOf("public StatusMensageria status()");
        int end = source.indexOf("@GetMapping(\"/falhas\")", start);
        assertTrue(start >= 0 && end > start);
        String method = source.substring(start, end);
        assertTrue(method.contains("consultarStatus.executar(tenant, enabled)"));
        assertFalse(method.contains("EntityManager"));
        assertFalse(method.contains("createQuery"));
        assertFalse(method.contains("@Transactional"));
        assertTrue(source.contains("hasAnyRole('SUPER_ADMIN','GERENTE_OBRA','AUDITOR')"));

        String useCase = Files.readString(Path.of("src/main/java/br/com/obra360/application/usecase/ConsultarStatusMensageria.java"));
        assertFalse(useCase.contains("org.springframework"));
        assertFalse(useCase.contains("jakarta.persistence"));
        assertFalse(useCase.contains("domain.entity"));
    }

    @Test void quarantineAndReplayDelegateToApplicationUseCases() throws Exception {
        Path root = Path.of("src/main/java/br/com/obra360");
        String controller = Files.readString(root.resolve("infrastructure/web/controller/MensageriaController.java"));
        assertTrue(controller.contains("listarFalhas.executar(tenant,page,size)"));
        assertTrue(controller.contains("reprocessarFalha.executar(TenantContext.getCurrentTenant(),id,Long.valueOf(actor.getName()))"));
        assertFalse(controller.contains("EntityManager"));
        assertFalse(controller.contains("FalhaMensageriaEntity"));
        assertFalse(controller.contains("EventoMensagemEntity"));

        for (String file : new String[] {"ListarFalhasMensageria.java", "RegistrarFalhaMensageria.java", "ReprocessarFalhaMensageria.java"}) {
            String useCase = Files.readString(root.resolve("application/usecase").resolve(file));
            assertFalse(useCase.contains("org.springframework"), file);
            assertFalse(useCase.contains("jakarta.persistence"), file);
            assertFalse(useCase.contains("domain.entity"), file);
            assertFalse(useCase.contains("infrastructure."), file);
        }
        String oldService = "src/main/java/br/com/obra360/application/service/MensageriaFalhasService.java";
        assertFalse(Files.exists(Path.of(oldService)), "Legacy quarantine service must not remain as a duplicate path");
    }
}
