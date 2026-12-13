package br.com.obra360.architecture;

import org.junit.jupiter.api.Test;
import java.nio.file.Files;
import java.nio.file.Path;
import static org.junit.jupiter.api.Assertions.*;

/** Scope-limited rule: this pilot slice is clean; legacy packages remain tracked migration debt. */
class MedicaoFisicaArchitectureBoundaryTest {
    private static final Path SOURCE = Path.of("src/main/java/br/com/obra360/application");

    @Test void applicationSliceDoesNotDependOnAdaptersOrFrameworks() throws Exception {
        for (String area : new String[]{"model", "port/out", "usecase"}) {
            Path root = SOURCE.resolve(area);
            try (var files = Files.walk(root)) {
                for (Path file : files.filter(path -> path.toString().endsWith(".java")).toList()) {
                    assertIndependent(file);
                }
            }
        }
        assertTrue(Files.exists(SOURCE.resolve("usecase/ListMedicoesFisicas.java")));
    }

    @Test void migratedServicesDoNotDependOnAdaptersOrFrameworks() throws Exception {
        for (String service : new String[]{"ProvisionamentoService", "PlanningDates", "PasswordRecoveryService", "GoogleIdentityService", "SharedUsageLimits", "LicencaService", "MensageriaOrdensService", "CronogramaDomainService", "NfeReceiptService", "EstoqueService", "AcessoFuncionarioService", "RhHistoricoService", "ComprasService"}) {
            assertIndependent(SOURCE.resolve("service/" + service + ".java"));
        }
    }

    @Test void httpControllerDelegatesAllMeasurementOperationsToTheApplication() throws Exception {
        Path root = Path.of("src/main/java/br/com/obra360");
        String controller = Files.readString(root.resolve("infrastructure/web/controller/MedicaoFisicaController.java"));
        assertTrue(controller.contains("GerenciarMedicoesFisicas"));
        assertFalse(controller.contains("EntityManager"));
        assertFalse(controller.contains("createQuery"));
        assertFalse(controller.contains("MedicaoFisicaEntity"));
        assertTrue(Files.readString(root.resolve("infrastructure/persistence/MedicaoFisicaJpaAdapter.java"))
                .contains("implements GerenciarMedicoesFisicasPort"));
    }

    private void assertIndependent(Path file) throws Exception {
        String source = Files.readString(file);
        for (String dependency : new String[]{"br.com.obra360.infrastructure", "br.com.obra360.domain.entity",
            "br.com.obra360.domain.repository", "jakarta.persistence", "org.springframework"}) {
            assertFalse(source.contains(dependency), file + " depends on " + dependency);
        }
    }
}
