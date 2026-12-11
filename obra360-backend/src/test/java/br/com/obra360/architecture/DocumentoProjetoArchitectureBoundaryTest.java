package br.com.obra360.architecture;

import org.junit.jupiter.api.Test;
import java.nio.file.Files;
import java.nio.file.Path;
import static org.junit.jupiter.api.Assertions.*;

class DocumentoProjetoArchitectureBoundaryTest {
    @Test void controllerDelegatesAndKeepsEndpointClosed() throws Exception {
        Path root = Path.of("src/main/java/br/com/obra360");
        String controller = Files.readString(root.resolve("infrastructure/web/controller/DocumentoProjetoController.java"));
        assertTrue(controller.contains("@PreAuthorize(\"denyAll()\")"));
        assertTrue(controller.contains("listarDocumentosProjeto.executar()"));
        assertTrue(controller.contains("listarDocumentosProjetoPorObra.executar(projetoId)"));
        assertTrue(controller.contains("cadastrarDocumentoProjeto.executar(documento)"));
        assertFalse(controller.contains("DocumentoProjetoRepository"));
        assertFalse(controller.contains("DocumentoProjetoEntity"));

        for (String file : new String[] {"ListarDocumentosProjeto.java", "ListarDocumentosProjetoPorObra.java", "CadastrarDocumentoProjeto.java"}) {
            String useCase = Files.readString(root.resolve("application/usecase").resolve(file));
            assertFalse(useCase.contains("org.springframework"));
            assertFalse(useCase.contains("jakarta.persistence"));
            assertFalse(useCase.contains("domain.entity"));
            assertFalse(useCase.contains("infrastructure."));
        }
        assertFalse(Files.exists(root.resolve("domain/repository/DocumentoProjetoRepository.java")));
    }

    @Test void documentoOperacionalArquivamentoUsaCasoDeUsoSemAcessoDiretoAInfraestrutura() throws Exception {
        Path root = Path.of("src/main/java/br/com/obra360");
        String controller = Files.readString(root.resolve("infrastructure/web/controller/DocumentoArquivamentoController.java"));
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
        String controller = Files.readString(root.resolve("infrastructure/web/controller/DocumentoDownloadController.java"));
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
