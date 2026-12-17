package br.com.obra360.architecture;

import org.junit.jupiter.api.Test;
import java.nio.file.Files;
import java.nio.file.Path;
import static org.junit.jupiter.api.Assertions.*;

class ConvitesArchitectureBoundaryTest {
    @Test void listControllerDelegatesAndApplicationTypesAreFrameworkFree() throws Exception {
        Path root = Path.of("src/main/java/br/com/obra360");
        String controller = Files.readString(root.resolve("infrastructure/web/controller/ConvitesController.java"));
        int start = controller.indexOf("public List<ConviteResumo> list()");
        int end = controller.indexOf("@PostMapping(\"/workspace/convites\")", start);
        assertTrue(start >= 0 && end > start);
        String method = controller.substring(start, end);
        assertTrue(method.contains("listarConvites.executar(tenant())"));
        assertFalse(method.contains("EntityManager"));
        assertFalse(method.contains("createQuery"));
        assertTrue(controller.contains("@PreAuthorize(\"hasRole('SUPER_ADMIN')\")"));
        assertTrue(controller.contains("criarConvite.executar(tenant(), request.email(), request.perfil(), actorId(actor))"));
        assertTrue(controller.contains("revogarConvite.executar(tenant(), id, actorId(actor))"));
        assertTrue(controller.contains("aceitarConvite.executar(request.token(), request.nome(), request.senha())"));
        assertFalse(controller.contains("EntityManager"));
        assertFalse(controller.contains("PasswordEncoder"));

        for (String file : new String[] {"ListarConvites.java", "CriarConvite.java", "RevogarConvite.java", "AceitarConvite.java"}) {
            String useCase = Files.readString(root.resolve("application/usecase").resolve(file));
            assertFalse(useCase.contains("org.springframework"));
            assertFalse(useCase.contains("jakarta.persistence"));
            assertFalse(useCase.contains("domain.entity"));
            assertFalse(useCase.contains("infrastructure."));
        }
    }
}
