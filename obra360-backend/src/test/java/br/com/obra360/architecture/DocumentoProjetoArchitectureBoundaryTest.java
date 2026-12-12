package br.com.obra360.architecture;

import org.junit.jupiter.api.Test;
import java.nio.file.Files;
import java.nio.file.Path;
import static org.junit.jupiter.api.Assertions.*;

class DocumentoProjetoArchitectureBoundaryTest {
    @Test void armazenamentoFisicoFicaNaInfraestrutura() throws Exception {
        Path root = Path.of("src/main/java/br/com/obra360");
        String port = Files.readString(root.resolve("application/port/out/DocumentStoragePort.java"));
        assertFalse(port.contains("org.springframework"));
        assertFalse(port.contains("jakarta.persistence"));
        assertFalse(port.contains("infrastructure."));
        assertFalse(Files.exists(root.resolve("application/service/DocumentStorage.java")));
        assertFalse(Files.exists(root.resolve("application/service/TenantStorageQuota.java")));
        String adapter = Files.readString(root.resolve("infrastructure/storage/DocumentStorage.java"));
        assertTrue(adapter.contains("implements DocumentStoragePort"));
    }

    @Test void controllerDelegatesAndKeepsEndpointClosed() throws Exception {
        Path root = Path.of("src/main/java/br/com/obra360");
        String controller = Files.readString(root.resolve("infrastructure/web/controller/DocumentoProjetoController.java"));
        assertTrue(controller.contains("@PreAuthorize(\"denyAll()\")"));
        assertTrue(controller.contains("catalogo.listar()"));
        assertTrue(controller.contains("catalogo.listarPorProjeto(projetoId)"));
        assertTrue(controller.contains("catalogo.cadastrar(documento)"));
        assertFalse(controller.contains("DocumentoProjetoRepository"));
        assertFalse(controller.contains("DocumentoProjetoEntity"));

        for (String file : new String[] {"usecase/DocumentoCatalogo.java", "port/out/DocumentoCatalogoPort.java"}) {
            String useCase = Files.readString(root.resolve("application").resolve(file));
            assertFalse(useCase.contains("org.springframework"));
            assertFalse(useCase.contains("jakarta.persistence"));
            assertFalse(useCase.contains("domain.entity"));
            assertFalse(useCase.contains("infrastructure."));
        }
        assertTrue(Files.readString(root.resolve("infrastructure/persistence/adapter/DocumentoCatalogoJpaAdapter.java"))
            .contains("implements DocumentoCatalogoPort"));
    }

    @Test void documentoOperacionalArquivamentoUsaCasoDeUsoSemAcessoDiretoAInfraestrutura() throws Exception {
        Path root = Path.of("src/main/java/br/com/obra360");
        String controller = Files.readString(root.resolve("infrastructure/web/controller/DocumentoOperacionalController.java"));
        assertTrue(controller.contains("@PostMapping(\"/{id}/arquivar\")"));
        assertTrue(controller.contains("arquivarDocumento.executar"));
        assertFalse(controller.contains("EntityManager"));
        assertFalse(controller.contains("DocumentoProjetoEntity"));
        assertFalse(controller.contains("OperacaoService"));

        String useCase = Files.readString(root.resolve("application/usecase/ArquivarDocumentoProjeto.java"));
        assertFalse(useCase.contains("org.springframework"));
        assertFalse(useCase.contains("jakarta.persistence"));
        assertFalse(useCase.contains("domain.entity"));
        assertFalse(useCase.contains("infrastructure."));
    }

    @Test void downloadDeDocumentoUsaCasoDeUsoEPortaDeAplicacao() throws Exception {
        Path root = Path.of("src/main/java/br/com/obra360");
        String controller = Files.readString(root.resolve("infrastructure/web/controller/DocumentoOperacionalController.java"));
        assertTrue(controller.contains("baixarDocumento.executar"));
        assertFalse(controller.contains("EntityManager"));
        assertFalse(controller.contains("DocumentStorage"));
        assertFalse(controller.contains("DocumentoProjetoEntity"));

        String useCase = Files.readString(root.resolve("application/usecase/BaixarDocumentoProjeto.java"));
        assertFalse(useCase.contains("org.springframework"));
        assertFalse(useCase.contains("jakarta.persistence"));
        assertFalse(useCase.contains("domain.entity"));
        assertFalse(useCase.contains("infrastructure."));
    }

    @Test void uploadOperacionalDelegaSemAcessoDiretoAEntidadesOuStorage() throws Exception {
        Path root = Path.of("src/main/java/br/com/obra360");
        String controller = Files.readString(root.resolve("infrastructure/web/controller/DocumentoOperacionalController.java"));
        assertTrue(controller.contains("enviarDocumento.executar"));
        assertFalse(controller.contains("EntityManager"));
        assertFalse(controller.contains("DocumentStorage"));
        assertFalse(controller.contains("DocumentoProjetoEntity"));

        String useCase = Files.readString(root.resolve("application/usecase/EnviarDocumentoProjeto.java"));
        assertFalse(useCase.contains("org.springframework"));
        assertFalse(useCase.contains("jakarta.persistence"));
        assertFalse(useCase.contains("domain.entity"));
        assertFalse(useCase.contains("infrastructure."));
    }
}
