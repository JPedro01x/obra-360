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

    @Test void qualidadeSegurancaDelegaSemExporPersistenciaEPermaneceFechada() throws Exception {
        Path root = Path.of("src/main/java/br/com/obra360");
        String controller = Files.readString(root.resolve("infrastructure/web/controller/QualidadeSegurancaController.java"));
        assertTrue(controller.contains("@PreAuthorize(\"denyAll()\")"));
        assertTrue(controller.contains("registrarOcorrencia.executar"));
        assertTrue(controller.contains("listarOcorrencias.executar"));
        assertTrue(controller.contains("atualizarStatus.executar"));
        assertFalse(controller.contains("OcorrenciaQualidadeEntity"));
        assertFalse(controller.contains("QualidadeSegurancaService"));

        for (String file : new String[] {"RegistrarOcorrenciaQualidade.java", "ListarOcorrenciasQualidade.java", "AtualizarStatusOcorrenciaQualidade.java"}) {
            String useCase = Files.readString(root.resolve("application/usecase").resolve(file));
            assertFalse(useCase.contains("org.springframework"));
            assertFalse(useCase.contains("jakarta.persistence"));
            assertFalse(useCase.contains("domain.entity"));
            assertFalse(useCase.contains("infrastructure."));
        }
    }

    @Test void operacoesDeArquivoDependemDePortaEAdaptadorDeInfraestrutura() throws Exception {
        Path root = Path.of("src/main/java/br/com/obra360");
        for (String file : new String[] {"QualidadeService.java", "ModeloReferenciaService.java"}) {
            String service = Files.readString(root.resolve("application/service").resolve(file));
            assertTrue(service.contains("ArquivoPrivadoPort"), file);
            assertFalse(service.contains("DocumentStorage"), file);
        }
        String adapter = Files.readString(root.resolve("infrastructure/storage/ArquivoPrivadoLocalAdapter.java"));
        assertTrue(adapter.contains("implements ArquivoPrivadoPort"));
        assertFalse(Files.readString(root.resolve("application/port/out/ArquivoPrivadoPort.java")).contains("infrastructure."));
    }

    @Test void implementacoesDeDiscoEQuotaNaoFicamNaAplicacao() throws Exception {
        Path root = Path.of("src/main/java/br/com/obra360");
        assertFalse(Files.exists(root.resolve("application/service/DocumentStorage.java")));
        assertFalse(Files.exists(root.resolve("application/service/TenantStorageQuota.java")));
        String adapter = Files.readString(root.resolve("infrastructure/storage/ArquivoPrivadoLocalAdapter.java"));
        assertTrue(adapter.contains("implements ArquivoPrivadoPort, ExportacaoArquivoPort"));
        String exportWorker = Files.readString(root.resolve("application/service/ExportacaoAsyncService.java"));
        assertTrue(exportWorker.contains("ExportacaoArquivoPort"));
        assertFalse(exportWorker.contains("DocumentStorage"));
    }

    @Test void concessaoERempcaoDeAcessoExternoDelegaParaCasosDeUso() throws Exception {
        Path root = Path.of("src/main/java/br/com/obra360");
        String controller = Files.readString(root.resolve("infrastructure/web/controller/AcessoExternoController.java"));
        assertTrue(controller.contains("concederAcessoExterno.executar"));
        assertTrue(controller.contains("revogarAcessoExterno.executar"));
        assertFalse(controller.contains("EntityManager"));
        assertFalse(controller.contains("AcessoExternoEntity"));
        assertFalse(controller.contains("OperacaoService"));

        for (String file : new String[] {"ConcederAcessoExterno.java", "RevogarAcessoExterno.java"}) {
            String useCase = Files.readString(root.resolve("application/usecase").resolve(file));
            assertFalse(useCase.contains("org.springframework"));
            assertFalse(useCase.contains("jakarta.persistence"));
            assertFalse(useCase.contains("domain.entity"));
            assertFalse(useCase.contains("infrastructure."));
        }
    }

    @Test void reservaDeUnidadeDoPortalDelegaSemPersistenciaNoController() throws Exception {
        Path root = Path.of("src/main/java/br/com/obra360");
        String controller = Files.readString(root.resolve("infrastructure/web/controller/ReservaUnidadeController.java"));
        assertTrue(controller.contains("reservarUnidadeCorretor.executar"));
        assertFalse(controller.contains("EntityManager"));
        assertFalse(controller.contains("UnidadeImobiliariaEntity"));
        assertFalse(controller.contains("OperacaoService"));

        String useCase = Files.readString(root.resolve("application/usecase/ReservarUnidadeCorretor.java"));
        assertFalse(useCase.contains("org.springframework"));
        assertFalse(useCase.contains("jakarta.persistence"));
        assertFalse(useCase.contains("domain.entity"));
        assertFalse(useCase.contains("infrastructure."));
    }

    @Test void leituraDePlantasPublicadasDelegaSemPersistenciaNoController() throws Exception {
        Path root = Path.of("src/main/java/br/com/obra360");
        String controller = Files.readString(root.resolve("infrastructure/web/controller/PlantaPublicadaClienteController.java"));
        assertTrue(controller.contains("listarPlantasPublicadasCliente.executar"));
        assertTrue(controller.contains("consultarPlantaPublicadaCliente.executar"));
        assertFalse(controller.contains("EntityManager"));
        assertFalse(controller.contains("ModeloRevisaoEntity"));

        for (String file : new String[] {"ListarPlantasPublicadasCliente.java", "ConsultarPlantaPublicadaCliente.java"}) {
            String useCase = Files.readString(root.resolve("application/usecase").resolve(file));
            assertFalse(useCase.contains("org.springframework"));
            assertFalse(useCase.contains("jakarta.persistence"));
            assertFalse(useCase.contains("domain.entity"));
            assertFalse(useCase.contains("infrastructure."));
        }
    }

    @Test void consultaDeDocumentosRhDelegaParaCasoDeUso() throws Exception {
        Path root = Path.of("src/main/java/br/com/obra360");
        String controller = Files.readString(root.resolve("infrastructure/web/controller/DocumentosRhConsultaController.java"));
        assertTrue(controller.contains("listarDocumentosRh.executar"));
        assertFalse(controller.contains("EntityManager"));
        assertFalse(controller.contains("RhDocumentoEntity"));
        String useCase = Files.readString(root.resolve("application/usecase/ListarDocumentosRh.java"));
        assertFalse(useCase.contains("org.springframework"));
        assertFalse(useCase.contains("jakarta.persistence"));
        assertFalse(useCase.contains("domain.entity"));
        assertFalse(useCase.contains("infrastructure."));
    }

    @Test void atualizacaoDeStatusDeDocumentoRhDelegaParaCasoDeUso() throws Exception {
        Path root = Path.of("src/main/java/br/com/obra360");
        String controller = Files.readString(root.resolve("infrastructure/web/controller/DocumentoRhStatusController.java"));
        assertTrue(controller.contains("atualizarStatusDocumentoRh.executar"));
        assertFalse(controller.contains("EntityManager"));
        assertFalse(controller.contains("RhDocumentoEntity"));
        String useCase = Files.readString(root.resolve("application/usecase/AtualizarStatusDocumentoRh.java"));
        assertFalse(useCase.contains("org.springframework"));
        assertFalse(useCase.contains("jakarta.persistence"));
        assertFalse(useCase.contains("domain.entity"));
        assertFalse(useCase.contains("infrastructure."));
    }

    @Test void consultaDeHistoricoRhDelegaParaCasoDeUso() throws Exception {
        Path root = Path.of("src/main/java/br/com/obra360");
        String controller = Files.readString(root.resolve("infrastructure/web/controller/HistoricoRhController.java"));
        assertTrue(controller.contains("consultarHistoricoRh.executar"));
        assertFalse(controller.contains("EntityManager"));
        assertFalse(controller.contains("RhHistoricoEntity"));
        String useCase = Files.readString(root.resolve("application/usecase/ConsultarHistoricoRh.java"));
        assertFalse(useCase.contains("org.springframework"));
        assertFalse(useCase.contains("jakarta.persistence"));
        assertFalse(useCase.contains("domain.entity"));
        assertFalse(useCase.contains("infrastructure."));
    }

    @Test void opcoesRhDelegamParaCasoDeUso() throws Exception {
        Path root = Path.of("src/main/java/br/com/obra360");
        String controller = Files.readString(root.resolve("infrastructure/web/controller/OpcoesRhController.java"));
        assertTrue(controller.contains("consultarOpcoesRh.executar"));
        assertFalse(controller.contains("EntityManager"));
        assertFalse(controller.contains("RhEstruturaEntity"));
        String useCase = Files.readString(root.resolve("application/usecase/ConsultarOpcoesRh.java"));
        assertFalse(useCase.contains("org.springframework"));
        assertFalse(useCase.contains("jakarta.persistence"));
        assertFalse(useCase.contains("domain.entity"));
        assertFalse(useCase.contains("infrastructure."));
    }
}
