package br.com.obra360.architecture;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

class NotificacoesArchitectureBoundaryTest {
    @Test void controllerDependeDoCasoDeUsoEInfraestruturaImplementaPorta() throws Exception {
        Path root = Path.of("src/main/java/br/com/obra360");
        String controller = Files.readString(root.resolve("infrastructure/web/controller/NotificacoesController.java"));
        assertTrue(controller.contains("ConsultarNotificacoes"));
        assertFalse(controller.contains("EntityManager"));
        assertFalse(controller.contains("NotificacaoEntity"));

        for (String path : new String[] {
                "application/usecase/ConsultarNotificacoes.java",
                "application/port/out/NotificacoesPort.java"}) {
            String source = Files.readString(root.resolve(path));
            assertFalse(source.contains("org.springframework"));
            assertFalse(source.contains("jakarta.persistence"));
            assertFalse(source.contains("domain.entity"));
            assertFalse(source.contains("infrastructure."));
        }
        assertTrue(Files.readString(root.resolve("infrastructure/persistence/adapter/NotificacoesJpaAdapter.java"))
                .contains("implements NotificacoesPort"));
    }

    @Test void statusDeMensageriaCalculaIndicadoresNaAplicacao() throws Exception {
        Path root = Path.of("src/main/java/br/com/obra360");
        String controller = Files.readString(root.resolve("infrastructure/web/controller/MensageriaController.java"));
        assertTrue(controller.contains("ConsultarStatusMensageria"));
        assertFalse(controller.contains("EntityManager"));
        for (String path : new String[] {
                "application/usecase/ConsultarStatusMensageria.java",
                "application/port/out/MensageriaStatusPort.java"}) {
            String source = Files.readString(root.resolve(path));
            assertFalse(source.contains("org.springframework"));
            assertFalse(source.contains("jakarta.persistence"));
            assertFalse(source.contains("domain.entity"));
            assertFalse(source.contains("infrastructure."));
        }
        assertTrue(Files.readString(root.resolve("infrastructure/persistence/adapter/MensageriaStatusJpaAdapter.java"))
                .contains("implements MensageriaStatusPort"));
    }

    @Test void portalDoColaboradorNaoAcessaPersistenciaNoController() throws Exception {
        Path root = Path.of("src/main/java/br/com/obra360");
        String controller = Files.readString(root.resolve("infrastructure/web/controller/ColaboradorController.java"));
        assertTrue(controller.contains("ConsultarPortalColaborador"));
        assertFalse(controller.contains("EntityManager"));
        assertFalse(controller.contains("RhFuncionarioEntity"));
        for (String path : new String[] {
                "application/usecase/ConsultarPortalColaborador.java",
                "application/port/out/PortalColaboradorPort.java"}) {
            String source = Files.readString(root.resolve(path));
            assertFalse(source.contains("org.springframework"));
            assertFalse(source.contains("jakarta.persistence"));
            assertFalse(source.contains("domain.entity"));
            assertFalse(source.contains("infrastructure."));
        }
        assertTrue(Files.readString(root.resolve("infrastructure/persistence/adapter/PortalColaboradorJpaAdapter.java"))
                .contains("implements PortalColaboradorPort"));
    }

    @Test void gerenciamentoDeSessoesMantemConsultasForaDoController() throws Exception {
        Path root = Path.of("src/main/java/br/com/obra360");
        String controller = Files.readString(root.resolve("infrastructure/web/controller/SessoesController.java"));
        assertTrue(controller.contains("GerenciarSessoesAcesso"));
        assertFalse(controller.contains("EntityManager"));
        assertFalse(controller.contains("SessaoEntity"));
        for (String path : new String[] {
                "application/usecase/GerenciarSessoesAcesso.java",
                "application/port/out/SessoesAcessoPort.java"}) {
            String source = Files.readString(root.resolve(path));
            assertFalse(source.contains("org.springframework"));
            assertFalse(source.contains("jakarta.persistence"));
            assertFalse(source.contains("domain.entity"));
            assertFalse(source.contains("infrastructure."));
        }
        assertTrue(Files.readString(root.resolve("infrastructure/persistence/adapter/SessoesAcessoJpaAdapter.java"))
                .contains("implements SessoesAcessoPort"));
    }

    @Test void diagnosticoQualidadeMantemConsultasERegrasForaDoController() throws Exception {
        Path root = Path.of("src/main/java/br/com/obra360");
        String controller = Files.readString(root.resolve("infrastructure/web/controller/QualidadeDadosController.java"));
        assertTrue(controller.contains("ConsultarDiagnosticoQualidade"));
        assertFalse(controller.contains("EntityManager"));
        assertFalse(controller.contains("createQuery"));
        for (String path : new String[] {
                "application/usecase/ConsultarDiagnosticoQualidade.java",
                "application/port/out/DiagnosticoQualidadePort.java"}) {
            String source = Files.readString(root.resolve(path));
            assertFalse(source.contains("org.springframework"));
            assertFalse(source.contains("jakarta.persistence"));
            assertFalse(source.contains("domain.entity"));
            assertFalse(source.contains("infrastructure."));
        }
        assertTrue(Files.readString(root.resolve("infrastructure/persistence/adapter/DiagnosticoQualidadeJpaAdapter.java"))
                .contains("implements DiagnosticoQualidadePort"));
    }

    @Test void preferenciasDePrivacidadeUsamCasoDeUsoEPortaDePersistencia() throws Exception {
        Path root = Path.of("src/main/java/br/com/obra360");
        String controller = Files.readString(root.resolve("infrastructure/web/controller/PrivacidadeController.java"));
        assertTrue(controller.contains("GerenciarPreferenciasPrivacidade"));
        assertFalse(controller.contains("EntityManager"));
        assertFalse(controller.contains("AceiteTermosEntity"));
        for (String path : new String[] {
                "application/usecase/GerenciarPreferenciasPrivacidade.java",
                "application/port/out/PrivacidadePort.java"}) {
            String source = Files.readString(root.resolve(path));
            assertFalse(source.contains("org.springframework"));
            assertFalse(source.contains("jakarta.persistence"));
            assertFalse(source.contains("domain.entity"));
            assertFalse(source.contains("infrastructure."));
        }
        assertTrue(Files.readString(root.resolve("infrastructure/persistence/adapter/PrivacidadeJpaAdapter.java"))
                .contains("implements PrivacidadePort"));
    }

    @Test void exportacaoContabilMantemFormatacaoEValidacaoForaDoController() throws Exception {
        Path root = Path.of("src/main/java/br/com/obra360");
        String controller = Files.readString(root.resolve("infrastructure/web/controller/PreparacaoTrabalhistaController.java"));
        assertTrue(controller.contains("PrepararExportacaoTrabalhista"));
        assertFalse(controller.contains("EntityManager"));
        assertFalse(controller.contains("createQuery"));
        for (String path : new String[] {
                "application/usecase/PrepararExportacaoTrabalhista.java",
                "application/port/out/PreparacaoTrabalhistaPort.java"}) {
            String source = Files.readString(root.resolve(path));
            assertFalse(source.contains("org.springframework"));
            assertFalse(source.contains("jakarta.persistence"));
            assertFalse(source.contains("domain.entity"));
            assertFalse(source.contains("infrastructure."));
        }
        assertTrue(Files.readString(root.resolve("infrastructure/persistence/adapter/PreparacaoTrabalhistaJpaAdapter.java"))
                .contains("implements PreparacaoTrabalhistaPort"));
    }

    @Test void exportacaoDaEmpresaOrquestraOperacoesSemPersistenciaNoController() throws Exception {
        Path root = Path.of("src/main/java/br/com/obra360");
        String controller = Files.readString(root.resolve("infrastructure/web/controller/ExportacaoEmpresaController.java"));
        assertTrue(controller.contains("GerenciarExportacaoEmpresa"));
        assertFalse(controller.contains("EntityManager"));
        assertFalse(controller.contains("PasswordEncoder"));
        for (String path : new String[] {
                "application/usecase/GerenciarExportacaoEmpresa.java",
                "application/port/out/ExportacaoEmpresaPort.java"}) {
            String source = Files.readString(root.resolve(path));
            assertFalse(source.contains("org.springframework"));
            assertFalse(source.contains("jakarta.persistence"));
            assertFalse(source.contains("domain.entity"));
            assertFalse(source.contains("infrastructure."));
        }
        assertTrue(Files.readString(root.resolve("infrastructure/persistence/adapter/ExportacaoEmpresaJpaAdapter.java"))
                .contains("implements ExportacaoEmpresaPort"));
    }

    @Test void convitesUsamCasoDeUsoEPortaSemPersistenciaNaWeb() throws Exception {
        Path root = Path.of("src/main/java/br/com/obra360");
        String controller = Files.readString(root.resolve("infrastructure/web/controller/ConvitesController.java"));
        assertTrue(controller.contains("GerenciarConvites"));
        assertFalse(controller.contains("EntityManager"));
        assertFalse(controller.contains("createQuery"));
        for (String path : new String[] {
                "application/usecase/GerenciarConvites.java",
                "application/port/out/ConvitesPort.java"}) {
            String source = Files.readString(root.resolve(path));
            assertFalse(source.contains("org.springframework"));
            assertFalse(source.contains("jakarta.persistence"));
            assertFalse(source.contains("domain.entity"));
            assertFalse(source.contains("infrastructure."));
        }
        assertTrue(Files.readString(root.resolve("infrastructure/persistence/adapter/ConvitesJpaAdapter.java"))
                .contains("implements ConvitesPort"));
    }

    @Test void contaMantemRegrasDeAcessoEAlteracaoDeCredenciaisForaDoController() throws Exception {
        Path root = Path.of("src/main/java/br/com/obra360");
        String controller = Files.readString(root.resolve("infrastructure/web/controller/ContaController.java"));
        assertTrue(controller.contains("GerenciarConta"));
        assertFalse(controller.contains("EntityManager"));
        assertFalse(controller.contains("PasswordEncoder"));
        for (String path : new String[] {"application/usecase/GerenciarConta.java", "application/port/out/ContaPort.java"}) {
            String source = Files.readString(root.resolve(path));
            assertFalse(source.contains("org.springframework"));
            assertFalse(source.contains("jakarta.persistence"));
            assertFalse(source.contains("domain.entity"));
            assertFalse(source.contains("infrastructure."));
        }
        assertTrue(Files.readString(root.resolve("infrastructure/persistence/adapter/ContaJpaAdapter.java"))
                .contains("implements ContaPort"));
    }

    @Test void gestaoComplementarNaoPersisteDiretamenteNaCamadaWeb() throws Exception {
        Path root = Path.of("src/main/java/br/com/obra360");
        String controller = Files.readString(root.resolve("infrastructure/web/controller/GestaoComplementarController.java"));
        assertTrue(controller.contains("GerenciarUnidadesECotacoes"));
        assertFalse(controller.contains("EntityManager"));
        assertFalse(controller.contains("createQuery"));
        for (String path : new String[] {"application/usecase/GerenciarUnidadesECotacoes.java",
                "application/port/out/GestaoComplementarPort.java"}) {
            String source = Files.readString(root.resolve(path));
            assertFalse(source.contains("org.springframework"));
            assertFalse(source.contains("jakarta.persistence"));
            assertFalse(source.contains("domain.entity"));
            assertFalse(source.contains("infrastructure."));
        }
        assertTrue(Files.readString(root.resolve("infrastructure/persistence/adapter/GestaoComplementarJpaAdapter.java"))
                .contains("implements GestaoComplementarPort"));
    }

    @Test void concessaoDeAcessoExternoUsaCasoDeUsoEAdaptador() throws Exception {
        Path root = Path.of("src/main/java/br/com/obra360");
        String controller = Files.readString(root.resolve("infrastructure/web/controller/ExternalPortalController.java"));
        assertTrue(controller.contains("accessManager.conceder"));
        assertTrue(controller.contains("accessManager.revogar"));
        assertTrue(controller.contains("accessManager.reservar"));
        assertTrue(controller.contains("accessManager.enviarProposta"));
        assertTrue(controller.contains("accessManager.abrirChamado"));
        String workspaceController = Files.readString(root.resolve("infrastructure/web/controller/WorkspaceController.java"));
        assertTrue(workspaceController.contains("acessosExternos.listar"));
        for (String path : new String[] {"application/usecase/GerenciarAcessosExternos.java",
                "application/port/out/AcessosExternosPort.java"}) {
            String source = Files.readString(root.resolve(path));
            assertFalse(source.contains("org.springframework"));
            assertFalse(source.contains("jakarta.persistence"));
            assertFalse(source.contains("domain.entity"));
            assertFalse(source.contains("infrastructure."));
        }
        assertTrue(Files.readString(root.resolve("infrastructure/persistence/adapter/AcessosExternosJpaAdapter.java"))
                .contains("implements AcessosExternosPort"));
    }

    @Test void consultasDoPortalExternoNaoAcessamJpaNoController() throws Exception {
        Path root = Path.of("src/main/java/br/com/obra360");
        String controller = Files.readString(root.resolve("infrastructure/web/controller/ExternalPortalController.java"));
        assertTrue(controller.contains("ConsultarPortalExterno"));
        assertFalse(controller.contains("EntityManager"));
        assertFalse(controller.contains("createQuery"));
        for (String path : new String[] {"application/usecase/ConsultarPortalExterno.java",
                "application/port/out/PortalExternoConsultaPort.java"}) {
            String source = Files.readString(root.resolve(path));
            assertFalse(source.contains("org.springframework"));
            assertFalse(source.contains("jakarta.persistence"));
            assertFalse(source.contains("domain.entity"));
            assertFalse(source.contains("infrastructure."));
        }
        assertTrue(Files.readString(root.resolve("infrastructure/persistence/adapter/PortalExternoConsultaJpaAdapter.java"))
                .contains("implements PortalExternoConsultaPort"));
    }

    @Test void dossieRhUsaCasoDeUsoEPortaSemJpaNoController() throws Exception {
        Path root = Path.of("src/main/java/br/com/obra360");
        String controller = Files.readString(root.resolve("infrastructure/web/controller/RhDossieController.java"));
        assertTrue(controller.contains("GerenciarRhDossie"));
        assertFalse(controller.contains("EntityManager"));
        assertFalse(controller.contains("createQuery"));
        for (String path : new String[] {"application/usecase/GerenciarRhDossie.java", "application/port/out/RhDossiePort.java"}) {
            String source = Files.readString(root.resolve(path));
            assertFalse(source.contains("org.springframework"));
            assertFalse(source.contains("jakarta.persistence"));
            assertFalse(source.contains("domain.entity"));
            assertFalse(source.contains("infrastructure."));
        }
        assertTrue(Files.readString(root.resolve("infrastructure/persistence/adapter/RhDossieJpaAdapter.java"))
                .contains("implements RhDossiePort"));
    }

    @Test void registrosArquivadosUsamCasoDeUsoEPortaSemJpaNoController() throws Exception {
        Path root = Path.of("src/main/java/br/com/obra360");
        String controller = Files.readString(root.resolve("infrastructure/web/controller/ArquivadosController.java"));
        assertTrue(controller.contains("GerenciarArquivados"));
        assertFalse(controller.contains("EntityManager"));
        assertFalse(controller.contains("createQuery"));
        for (String path : new String[] {"application/usecase/GerenciarArquivados.java", "application/port/out/ArquivadosPort.java"}) {
            String source = Files.readString(root.resolve(path));
            assertFalse(source.contains("org.springframework"));
            assertFalse(source.contains("jakarta.persistence"));
            assertFalse(source.contains("domain.entity"));
            assertFalse(source.contains("infrastructure."));
        }
        assertTrue(Files.readString(root.resolve("infrastructure/persistence/adapter/ArquivadosJpaAdapter.java"))
                .contains("implements ArquivadosPort"));
    }

    @Test void configuracaoDeProjetoUsaCasoDeUsoEPortaSemJpaNoController() throws Exception {
        Path root = Path.of("src/main/java/br/com/obra360");
        String controller = Files.readString(root.resolve("infrastructure/web/controller/ProjetoConfiguracaoController.java"));
        assertTrue(controller.contains("GerenciarConfiguracaoProjeto"));
        assertFalse(controller.contains("EntityManager"));
        assertFalse(controller.contains("createQuery"));
        for (String path : new String[] {"application/usecase/GerenciarConfiguracaoProjeto.java", "application/port/out/ConfiguracaoProjetoPort.java"}) {
            String source = Files.readString(root.resolve(path));
            assertFalse(source.contains("org.springframework"));
            assertFalse(source.contains("jakarta.persistence"));
            assertFalse(source.contains("domain.entity"));
            assertFalse(source.contains("infrastructure."));
        }
        assertTrue(Files.readString(root.resolve("infrastructure/persistence/adapter/ConfiguracaoProjetoJpaAdapter.java"))
                .contains("implements ConfiguracaoProjetoPort"));
    }
}
