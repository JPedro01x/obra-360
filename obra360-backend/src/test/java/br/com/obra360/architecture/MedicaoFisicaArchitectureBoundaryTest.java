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
                    String source = Files.readString(file);
                    assertFalse(source.contains("br.com.obra360.infrastructure"), file + " imports infrastructure");
                    assertFalse(source.contains("br.com.obra360.domain.entity"), file + " imports persistence entities");
                    assertFalse(source.contains("jakarta.persistence"), file + " imports JPA");
                    assertFalse(source.contains("org.springframework"), file + " imports Spring");
                }
            }
        }
        assertTrue(Files.exists(SOURCE.resolve("usecase/ListMedicoesFisicas.java")));
        assertTrue(Files.exists(SOURCE.resolve("usecase/GerenciarMedicaoFisica.java")));
        String controller = Files.readString(Path.of("src/main/java/br/com/obra360/infrastructure/web/controller/MedicaoFisicaController.java"));
        assertDelegates(controller, "public MedicaoFisicaRegistro create", "@PutMapping(\"/{id}\")");
        assertDelegates(controller, "public MedicaoFisicaRegistro update", "@PostMapping(\"/{id}/aprovar\")");
        assertDelegates(controller, "public MedicaoFisicaRegistro approve", "@PostMapping(\"/{id}/liberar\")");
        assertDelegates(controller, "public MedicaoFisicaRegistro release", "private Long tenant()", "gerenciarMedicaoFisica.");
        assertDelegates(controller, "public MedicaoFisicaAnexoResumo attach", "@GetMapping(\"/{id}/anexos/{attachmentId}/arquivo\")", "gerenciarAnexosMedicaoFisica.");
        assertDelegates(controller, "public ResponseEntity<ByteArrayResource> downloadAttachment", "public MedicaoFisicaRegistro create", "gerenciarAnexosMedicaoFisica.");
        assertTrue(Files.exists(Path.of("src/main/java/br/com/obra360/infrastructure/persistence/adapter/MedicaoFisicaMutationJpaAdapter.java")));
        assertTrue(Files.exists(Path.of("src/main/java/br/com/obra360/infrastructure/persistence/adapter/MedicaoFisicaAnexoJpaAdapter.java")));
    }

    private void assertDelegates(String source, String method, String end) {
        assertDelegates(source, method, end, "gerenciarMedicaoFisica.");
    }

    private void assertDelegates(String source, String method, String end, String useCase) {
        String body = source.substring(source.indexOf(method), source.indexOf(end, source.indexOf(method)));
        assertTrue(body.contains(useCase), method + " must delegate to the application use case");
        assertFalse(body.contains("em."), method + " must not access JPA directly");
        assertFalse(body.contains("operation."), method + " must not call the legacy service directly");
    }
}
