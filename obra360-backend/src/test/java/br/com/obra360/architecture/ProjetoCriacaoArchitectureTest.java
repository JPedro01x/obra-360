package br.com.obra360.architecture;

import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ProjetoCriacaoArchitectureTest {
    private static final Path ROOT = Path.of("src/main/java/br/com/obra360");

    @Test
    void projectCreationUseCaseDoesNotDependOnWebOrPersistenceFrameworks() throws Exception {
        String useCase = Files.readString(ROOT.resolve("application/usecase/CriarProjeto.java"));
        assertFalse(useCase.contains("org.springframework"));
        assertFalse(useCase.contains("jakarta.persistence"));
        assertFalse(useCase.contains("EntityManager"));
        assertFalse(useCase.contains("ProjetoObraEntity"));
    }

    @Test
    void createProjectControllerMethodDelegatesWithoutPersistingEntities() throws Exception {
        String controller = Files.readString(ROOT.resolve("infrastructure/web/controller/WorkspaceController.java"));
        String method = controller.substring(controller.indexOf("@PostMapping(\"/projetos\")"),
                controller.indexOf("@GetMapping(\"/engenheiros\")"));
        assertTrue(method.contains("criarProjeto.executar("));
        assertFalse(method.contains("em.persist("));
        assertFalse(method.contains("ProjetoObraEntity.builder()"));
        assertTrue(Files.exists(ROOT.resolve("infrastructure/persistence/adapter/ProjetoCriacaoJpaAdapter.java")));
    }

    @Test
    void updateProjectControllerMethodDelegatesWithoutLoadingJpaEntities() throws Exception {
        String controller = Files.readString(ROOT.resolve("infrastructure/web/controller/WorkspaceController.java"));
        String method = controller.substring(controller.indexOf("@PutMapping(\"/projetos/{id}\")"),
                controller.indexOf("public record ProjectRequest"));
        assertTrue(method.contains("atualizarProjeto.executar("));
        assertFalse(method.contains("em.find("));
        assertFalse(method.contains("ProjetoObraEntity"));
        assertTrue(Files.exists(ROOT.resolve("application/usecase/AtualizarProjeto.java")));
    }

    @Test
    void updateProjectUseCaseDoesNotDependOnWebOrPersistenceFrameworks() throws Exception {
        String useCase = Files.readString(ROOT.resolve("application/usecase/AtualizarProjeto.java"));
        assertFalse(useCase.contains("org.springframework"));
        assertFalse(useCase.contains("jakarta.persistence"));
        assertFalse(useCase.contains("EntityManager"));
        assertFalse(useCase.contains("ProjetoObraEntity"));
    }

    @Test
    void archiveProjectControllerMethodDelegatesToUseCase() throws Exception {
        String controller = Files.readString(ROOT.resolve("infrastructure/web/controller/ExclusaoCadastroController.java"));
        String method = controller.substring(controller.indexOf("@PostMapping(\"/projetos/{id}/arquivar\")"),
                controller.indexOf("@PostMapping(\"/fornecedores/{id}/arquivar\")"));
        assertTrue(method.contains("arquivarProjeto.executar("));
        assertFalse(method.contains("service.project("));
        assertTrue(Files.exists(ROOT.resolve("application/usecase/ArquivarProjeto.java")));
    }

    @Test
    void archiveProjectUseCaseDoesNotDependOnWebOrPersistenceFrameworks() throws Exception {
        String useCase = Files.readString(ROOT.resolve("application/usecase/ArquivarProjeto.java"));
        assertFalse(useCase.contains("org.springframework"));
        assertFalse(useCase.contains("jakarta.persistence"));
        assertFalse(useCase.contains("EntityManager"));
        assertFalse(useCase.contains("ProjetoObraEntity"));
    }

    @Test
    void restoreProjectControllerPathDelegatesToUseCaseBeforeLegacyCategories() throws Exception {
        String controller = Files.readString(ROOT.resolve("infrastructure/web/controller/ArquivadosController.java"));
        String method = controller.substring(controller.indexOf("public void restore("),
                controller.indexOf("@DeleteMapping"));
        assertTrue(method.contains("restaurarProjeto.executar("));
        assertTrue(method.indexOf("restaurarProjeto.executar(") < method.indexOf("findArchived(definition, id)"));
        assertTrue(Files.exists(ROOT.resolve("application/usecase/RestaurarProjeto.java")));
    }

    @Test
    void restoreProjectUseCaseDoesNotDependOnWebOrPersistenceFrameworks() throws Exception {
        String useCase = Files.readString(ROOT.resolve("application/usecase/RestaurarProjeto.java"));
        assertFalse(useCase.contains("org.springframework"));
        assertFalse(useCase.contains("jakarta.persistence"));
        assertFalse(useCase.contains("EntityManager"));
        assertFalse(useCase.contains("ProjetoObraEntity"));
    }

    @Test
    void archivedProjectListingControllerDelegatesToUseCase() throws Exception {
        String controller = Files.readString(ROOT.resolve("infrastructure/web/controller/ArquivadosController.java"));
        String method = controller.substring(controller.indexOf("public ArchivePage list("),
                controller.indexOf("@PostMapping"));
        int projectBranch = method.indexOf("if (\"projetos\".equals(category))");
        int legacyBranch = method.indexOf("var tenant = TenantContext.getCurrentTenant()");
        String projectListing = method.substring(projectBranch, legacyBranch);
        assertTrue(projectListing.contains("listarProjetosArquivados.executar("));
        assertFalse(projectListing.contains("em.createQuery("));
        assertTrue(Files.exists(ROOT.resolve("application/usecase/ListarProjetosArquivados.java")));
    }

    @Test
    void archivedCatalogListingDelegatesToUseCaseWithoutJpaInControllerPath() throws Exception {
        String controller = Files.readString(ROOT.resolve("infrastructure/web/controller/ArquivadosController.java"));
        String method = controller.substring(controller.indexOf("public ArchivePage list("), controller.indexOf("@PostMapping"));
        assertTrue(method.contains("listarRegistrosArquivados.executar(tenant, category, page)"));
        assertFalse(method.contains("em.createQuery("));
        String useCase = Files.readString(ROOT.resolve("application/usecase/ListarRegistrosArquivados.java"));
        assertFalse(useCase.contains("org.springframework"));
        assertFalse(useCase.contains("jakarta.persistence"));
        assertFalse(useCase.contains("infrastructure."));
    }

    @Test
    void archivedProjectListingUseCaseDoesNotDependOnWebOrPersistenceFrameworks() throws Exception {
        String useCase = Files.readString(ROOT.resolve("application/usecase/ListarProjetosArquivados.java"));
        assertFalse(useCase.contains("org.springframework"));
        assertFalse(useCase.contains("jakarta.persistence"));
        assertFalse(useCase.contains("EntityManager"));
        assertFalse(useCase.contains("ProjetoObraEntity"));
    }

    @Test
    void plannedMaterialControllerMethodsDelegateToUseCases() throws Exception {
        String controller = Files.readString(ROOT.resolve("infrastructure/web/controller/ProjetoConfiguracaoController.java"));
        String create = controller.substring(controller.indexOf("public void addMaterial("),
                controller.indexOf("@PutMapping(\"/{id}/configuracao/materiais/{materialId:"));
        String update = controller.substring(controller.indexOf("public void editMaterial("),
                controller.indexOf("@PutMapping(\"/{id}/configuracao/clientes/{acessoId}\")"));
        assertTrue(create.contains("planejarMaterialProjeto.executar("));
        assertTrue(update.contains("atualizarMaterialPlanejadoProjeto.executar("));
        assertFalse(create.contains("em.persist("));
        assertFalse(update.contains("em.find("));
    }

    @Test
    void plannedMaterialUseCasesDoNotDependOnWebOrPersistenceFrameworks() throws Exception {
        for (String path : List.of("application/usecase/PlanejarMaterialProjeto.java",
                "application/usecase/AtualizarMaterialPlanejadoProjeto.java")) {
            String useCase = Files.readString(ROOT.resolve(path));
            assertFalse(useCase.contains("org.springframework"));
            assertFalse(useCase.contains("jakarta.persistence"));
            assertFalse(useCase.contains("EntityManager"));
            assertFalse(useCase.contains("MaterialPlanejadoObraEntity"));
        }
    }

    @Test
    void copyTeamControllerMethodDelegatesToUseCase() throws Exception {
        String controller = Files.readString(ROOT.resolve("infrastructure/web/controller/ProjetoConfiguracaoController.java"));
        String method = controller.substring(controller.indexOf("public void copyTeam("),
                controller.indexOf("@PostMapping(\"/{id}/configuracao/materiais\")"));
        assertTrue(method.contains("copiarEquipeProjeto.executar("));
        assertFalse(method.contains("em.createQuery("));
        assertFalse(method.contains("operations.createTeam("));
        assertTrue(Files.exists(ROOT.resolve("application/usecase/CopiarEquipeProjeto.java")));
    }

    @Test
    void copyTeamUseCaseDoesNotDependOnWebOrPersistenceFrameworks() throws Exception {
        String useCase = Files.readString(ROOT.resolve("application/usecase/CopiarEquipeProjeto.java"));
        assertFalse(useCase.contains("org.springframework"));
        assertFalse(useCase.contains("jakarta.persistence"));
        assertFalse(useCase.contains("EntityManager"));
        assertFalse(useCase.contains("EquipeTrabalhoEntity"));
    }

    @Test
    void clientUnitControllerMethodDelegatesToUseCase() throws Exception {
        String controller = Files.readString(ROOT.resolve("infrastructure/web/controller/ProjetoConfiguracaoController.java"));
        String method = controller.substring(controller.indexOf("public void editClientUnit("),
                controller.indexOf("public record ClientUnit"));
        assertTrue(method.contains("atualizarUnidadeAcessoCliente.executar("));
        assertFalse(method.contains("em.find("));
        assertFalse(method.contains("operations.audit("));
        assertTrue(Files.exists(ROOT.resolve("application/usecase/AtualizarUnidadeAcessoCliente.java")));
    }

    @Test
    void clientUnitUseCaseDoesNotDependOnWebOrPersistenceFrameworks() throws Exception {
        String useCase = Files.readString(ROOT.resolve("application/usecase/AtualizarUnidadeAcessoCliente.java"));
        assertFalse(useCase.contains("org.springframework"));
        assertFalse(useCase.contains("jakarta.persistence"));
        assertFalse(useCase.contains("EntityManager"));
        assertFalse(useCase.contains("AcessoExternoEntity"));
    }

    @Test
    void projectAssignmentControllerMethodDelegatesToUseCase() throws Exception {
        String controller = Files.readString(ROOT.resolve("infrastructure/web/controller/ProjetoConfiguracaoController.java"));
        String method = controller.substring(controller.indexOf("public Map<String,Object> assign("),
                controller.indexOf("@PutMapping(\"/{id}/configuracao/{etapa}/dispensa\")"));
        assertTrue(method.contains("atribuirResponsaveisProjeto.executar("));
        assertFalse(method.contains("em.find("));
        assertFalse(method.contains("rhHistory."));
        assertFalse(method.contains("notifications."));
        assertTrue(Files.exists(ROOT.resolve("application/usecase/AtribuirResponsaveisProjetoUseCase.java")));
    }

    @Test
    void projectAssignmentUseCaseDoesNotDependOnWebOrPersistenceFrameworks() throws Exception {
        String useCase = Files.readString(ROOT.resolve("application/usecase/AtribuirResponsaveisProjetoUseCase.java"));
        assertFalse(useCase.contains("org.springframework"));
        assertFalse(useCase.contains("jakarta.persistence"));
        assertFalse(useCase.contains("EntityManager"));
        assertFalse(useCase.contains("RhFuncionarioEntity"));
    }

    @Test
    void projectWaiverControllerMethodDelegatesToUseCase() throws Exception {
        String controller = Files.readString(ROOT.resolve("infrastructure/web/controller/ProjetoConfiguracaoController.java"));
        String method = controller.substring(controller.indexOf("public Map<String,Object> waive("),
                controller.indexOf("public record EmployeeAssignment"));
        assertTrue(method.contains("dispensarEtapaProjeto.executar("));
        assertFalse(method.contains("em.find("));
        assertFalse(method.contains("em.persist("));
        assertTrue(Files.exists(ROOT.resolve("application/usecase/DispensarEtapaProjeto.java")));
    }

    @Test
    void projectWaiverUseCaseDoesNotDependOnWebOrPersistenceFrameworks() throws Exception {
        String useCase = Files.readString(ROOT.resolve("application/usecase/DispensarEtapaProjeto.java"));
        assertFalse(useCase.contains("org.springframework"));
        assertFalse(useCase.contains("jakarta.persistence"));
        assertFalse(useCase.contains("EntityManager"));
        assertFalse(useCase.contains("ProjetoConfiguracaoEtapaEntity"));
    }

    @Test
    void projectConfigurationReadControllersDelegateToUseCases() throws Exception {
        String controller = Files.readString(ROOT.resolve("infrastructure/web/controller/ProjetoConfiguracaoController.java"));
        String available = controller.substring(controller.indexOf("public List<EquipeDisponivelProjeto> availableTeams("),
                controller.indexOf("@PostMapping(\"/{id}/configuracao/equipes/{equipeId}\")"));
        String options = controller.substring(controller.indexOf("public OpcoesConfiguracaoProjeto options("),
                controller.indexOf("@PutMapping(\"/{id}/responsaveis\")"));
        assertTrue(available.contains("listarEquipesDisponiveis.executar("));
        assertFalse(available.contains("em.createQuery("));
        assertTrue(options.contains("listarOpcoesConfiguracao.executar("));
        assertFalse(options.contains("em.createQuery("));
    }

    @Test
    void projectConfigurationReadUseCasesAndModelsDoNotDependOnFrameworks() throws Exception {
        for (String path : List.of("application/usecase/ListarEquipesDisponiveisProjeto.java",
                "application/usecase/ListarOpcoesConfiguracaoProjeto.java")) {
            String useCase = Files.readString(ROOT.resolve(path));
            assertFalse(useCase.contains("org.springframework"));
            assertFalse(useCase.contains("jakarta.persistence"));
            assertFalse(useCase.contains("EntityManager"));
            assertFalse(useCase.contains("ProjetoObraEntity"));
        }
        for (String path : List.of("application/model/EquipeDisponivelProjeto.java",
                "application/model/FuncionarioOpcaoProjeto.java", "application/model/EquipeOpcaoProjeto.java",
                "application/model/OpcoesConfiguracaoProjeto.java")) {
            String model = Files.readString(ROOT.resolve(path));
            assertFalse(model.contains("org.springframework"));
            assertFalse(model.contains("jakarta.persistence"));
            assertFalse(model.contains("EntityManager"));
        }
    }

    @Test
    void projectCepControllerDelegatesProjectScopeAndLookupToUseCase() throws Exception {
        String controller = Files.readString(ROOT.resolve("infrastructure/web/controller/ProjetoConfiguracaoController.java"));
        String method = controller.substring(controller.indexOf("public Map<String, String> resolveCep("),
                controller.indexOf("@PostMapping(\"/{id}/configuracao/materiais/{materialId}/lojas\")"));
        assertTrue(method.contains("resolverCepProjeto.executar("));
        assertFalse(method.contains("project(id)"));
        assertTrue(Files.exists(ROOT.resolve("infrastructure/persistence/adapter/ResolverCepProjetoJpaAdapter.java")));
    }

    @Test
    void projectCepUseCaseDoesNotDependOnWebOrPersistenceFrameworks() throws Exception {
        String useCase = Files.readString(ROOT.resolve("application/usecase/ResolverCepProjeto.java"));
        assertFalse(useCase.contains("org.springframework"));
        assertFalse(useCase.contains("jakarta.persistence"));
        assertFalse(useCase.contains("EntityManager"));
        assertFalse(useCase.contains("ProjetoObraEntity"));
    }

    @Test
    void plannedMaterialStoreSearchControllerDelegatesToUseCase() throws Exception {
        String controller = Files.readString(ROOT.resolve("infrastructure/web/controller/ProjetoConfiguracaoController.java"));
        String method = controller.substring(controller.indexOf("public List<LojaMaterialProjeto> findStores("),
                controller.indexOf("public record PlannedMaterial"));
        assertTrue(method.contains("buscarLojasMaterialProjeto.executar("));
        assertFalse(method.contains("em.find("));
        assertFalse(method.contains("project(id)"));
        assertTrue(Files.exists(ROOT.resolve("infrastructure/integration/adapter/BuscarLojasMaterialProjetoAdapter.java")));
    }

    @Test
    void plannedMaterialStoreSearchUseCaseDoesNotDependOnFrameworksOrPersistence() throws Exception {
        String useCase = Files.readString(ROOT.resolve("application/usecase/BuscarLojasMaterialProjeto.java"));
        assertFalse(useCase.contains("org.springframework"));
        assertFalse(useCase.contains("jakarta.persistence"));
        assertFalse(useCase.contains("EntityManager"));
        assertFalse(useCase.contains("MaterialPlanejadoObraEntity"));
    }

    @Test
    void projectConfigurationSummaryControllerDelegatesWithoutDirectQueries() throws Exception {
        String controller = Files.readString(ROOT.resolve("infrastructure/web/controller/ProjetoConfiguracaoController.java"));
        String method = controller.substring(controller.indexOf("public Map<String,Object> summary("),
                controller.indexOf("@GetMapping(\"/{id}/configuracao/equipes-disponiveis\")"));
        assertTrue(method.contains("consultarConfiguracaoProjeto.executar("));
        assertFalse(method.contains("em.createQuery("));
        assertFalse(method.contains("ProjetoObraEntity"));
        assertTrue(Files.exists(ROOT.resolve("infrastructure/persistence/adapter/ConsultarConfiguracaoProjetoJpaAdapter.java")));
    }

    @Test
    void projectConfigurationSummaryUseCaseAndModelDoNotDependOnFrameworks() throws Exception {
        String useCase = Files.readString(ROOT.resolve("application/usecase/ConsultarConfiguracaoProjeto.java"));
        String model = Files.readString(ROOT.resolve("application/model/ProjetoConfiguracaoResumo.java"));
        assertFalse(useCase.contains("org.springframework"));
        assertFalse(useCase.contains("jakarta.persistence"));
        assertFalse(useCase.contains("EntityManager"));
        assertFalse(model.contains("org.springframework"));
        assertFalse(model.contains("jakarta.persistence"));
    }

    @Test
    void projectConfigurationControllerDoesNotDependOnPersistenceOrEntities() throws Exception {
        String controller = Files.readString(ROOT.resolve("infrastructure/web/controller/ProjetoConfiguracaoController.java"));
        assertFalse(controller.contains("EntityManager"));
        assertFalse(controller.contains("createQuery("));
        assertFalse(controller.contains("ProjetoObraEntity"));
        assertFalse(controller.contains("MaterialPlanejadoObraEntity"));
    }

    @Test
    void passwordChangeControllerDelegatesToUseCaseWithoutWritingTheEntity() throws Exception {
        String controller = Files.readString(ROOT.resolve("infrastructure/web/controller/ContaController.java"));
        String method = controller.substring(controller.indexOf("public void changePassword("),
                controller.indexOf("@PatchMapping(\"/usuarios/{id}\")"));
        assertTrue(method.contains("alterarSenha.executar("));
        assertFalse(method.contains("em.find("));
        assertFalse(method.contains("setSenhaHash("));
        assertTrue(Files.exists(ROOT.resolve("infrastructure/persistence/adapter/AlterarSenhaJpaAdapter.java")));
    }

    @Test
    void passwordChangeUseCaseDoesNotDependOnSpringOrPersistence() throws Exception {
        String useCase = Files.readString(ROOT.resolve("application/usecase/AlterarSenha.java"));
        assertFalse(useCase.contains("org.springframework"));
        assertFalse(useCase.contains("jakarta.persistence"));
        assertFalse(useCase.contains("EntityManager"));
        assertFalse(useCase.contains("UsuarioEntity"));
    }

    @Test
    void administrativeUserUpdateControllerDelegatesWithoutEntityPersistence() throws Exception {
        String controller = Files.readString(ROOT.resolve("infrastructure/web/controller/ContaController.java"));
        String method = controller.substring(controller.indexOf("public UsuarioContaAtualizado update("),
                controller.indexOf("public record PasswordRequest"));
        assertTrue(method.contains("atualizarUsuarioConta.executar("));
        assertFalse(method.contains("em.find("));
        assertFalse(method.contains("setSenhaHash("));
        assertFalse(controller.contains("EntityManager"));
        assertFalse(controller.contains("UsuarioEntity"));
        assertTrue(Files.exists(ROOT.resolve("infrastructure/persistence/adapter/AtualizarUsuarioContaJpaAdapter.java")));
    }

    @Test
    void administrativeUserUpdateUseCaseAndModelsDoNotDependOnFrameworks() throws Exception {
        String useCase = Files.readString(ROOT.resolve("application/usecase/AtualizarUsuarioConta.java"));
        for (String path : List.of("application/model/AtualizacaoContaUsuario.java", "application/model/UsuarioContaAtualizado.java")) {
            String model = Files.readString(ROOT.resolve(path));
            assertFalse(model.contains("org.springframework"));
            assertFalse(model.contains("jakarta.persistence"));
        }
        assertFalse(useCase.contains("org.springframework"));
        assertFalse(useCase.contains("jakarta.persistence"));
        assertFalse(useCase.contains("EntityManager"));
        assertFalse(useCase.contains("UsuarioEntity"));
    }

    @Test
    void loginControllerDelegatesAuthenticationWithoutDoingPersistenceOrCredentialChecks() throws Exception {
        String controller = Files.readString(ROOT.resolve("infrastructure/web/controller/AuthController.java"));
        String method = controller.substring(controller.indexOf("public ResponseEntity<?> login("),
                controller.indexOf("@PostMapping(\"/renovar\")"));
        assertTrue(method.contains("autenticarUsuario.executar("));
        assertFalse(method.contains("usuarioRepository"));
        assertFalse(method.contains("passwordEncoder"));
        assertFalse(method.contains("em.refresh("));
        assertFalse(method.contains("jwtService.issue("));
        assertFalse(method.contains("@Transactional"));
    }

    @Test
    void authenticationUseCaseAndModelsDoNotDependOnFrameworks() throws Exception {
        String useCase = Files.readString(ROOT.resolve("application/usecase/AutenticarUsuario.java"));
        for (String path : List.of("application/model/CredenciaisLogin.java", "application/model/ResultadoLogin.java",
                "application/model/SessaoLogin.java")) {
            String model = Files.readString(ROOT.resolve(path));
            assertFalse(model.contains("org.springframework"));
            assertFalse(model.contains("jakarta.persistence"));
        }
        assertFalse(useCase.contains("org.springframework"));
        assertFalse(useCase.contains("jakarta.persistence"));
        assertFalse(useCase.contains("UsuarioEntity"));
        assertTrue(Files.exists(ROOT.resolve("infrastructure/persistence/adapter/AutenticarUsuarioJpaAdapter.java")));
    }

    @Test
    void sessionRenewalControllerDelegatesWithoutCallingPersistenceServiceDirectly() throws Exception {
        String controller = Files.readString(ROOT.resolve("infrastructure/web/controller/AuthController.java"));
        String method = controller.substring(controller.indexOf("public ResponseEntity<?> renew("),
                controller.indexOf("@PostMapping(\"/cadastrar\")"));
        assertTrue(method.contains("renovarSessao.executar("));
        assertFalse(method.contains("refreshSessions.renew("));
        assertFalse(method.contains("EntityManager"));
        assertTrue(Files.exists(ROOT.resolve("infrastructure/security/RenovarSessaoAdapter.java")));
    }

    @Test
    void sessionRenewalUseCaseAndModelDoNotDependOnFrameworks() throws Exception {
        String useCase = Files.readString(ROOT.resolve("application/usecase/RenovarSessao.java"));
        String model = Files.readString(ROOT.resolve("application/model/SessaoRenovada.java"));
        assertFalse(useCase.contains("org.springframework"));
        assertFalse(useCase.contains("jakarta.persistence"));
        assertFalse(model.contains("org.springframework"));
        assertFalse(model.contains("jakarta.persistence"));
    }

    @Test
    void userRegistrationControllerDelegatesWithoutCreatingEntitiesOrHashingPasswords() throws Exception {
        String controller = Files.readString(ROOT.resolve("infrastructure/web/controller/AuthController.java"));
        String method = controller.substring(controller.indexOf("public ResponseEntity<UsuarioContaCriada> cadastrar("),
                controller.indexOf("public record CreateUserRequest"));
        assertTrue(method.contains("criarContaUsuario.executar("));
        assertFalse(method.contains("UsuarioEntity.builder()"));
        assertFalse(method.contains("usuarioRepository.save("));
        assertFalse(method.contains("passwordEncoder.encode("));
        assertFalse(method.contains("licenca.user("));
        assertFalse(method.contains("operation.audit("));
    }

    @Test
    void userRegistrationUseCaseAndModelsDoNotDependOnFrameworks() throws Exception {
        String useCase = Files.readString(ROOT.resolve("application/usecase/CriarContaUsuario.java"));
        for (String path : List.of("application/model/NovaContaUsuario.java", "application/model/UsuarioContaCriada.java")) {
            String model = Files.readString(ROOT.resolve(path));
            assertFalse(model.contains("org.springframework"));
            assertFalse(model.contains("jakarta.persistence"));
        }
        assertFalse(useCase.contains("org.springframework"));
        assertFalse(useCase.contains("jakarta.persistence"));
        assertFalse(useCase.contains("UsuarioEntity"));
        assertTrue(Files.exists(ROOT.resolve("infrastructure/persistence/adapter/CriarContaUsuarioJpaAdapter.java")));
    }

    @Test
    void sessionsControllerDelegatesEveryOperationWithoutJpaEntities() throws Exception {
        String controller = Files.readString(ROOT.resolve("infrastructure/web/controller/SessoesController.java"));
        assertTrue(controller.contains("gerenciarSessoes.listar("));
        assertTrue(controller.contains("gerenciarSessoes.revogar("));
        assertTrue(controller.contains("gerenciarSessoes.encerrar("));
        assertTrue(controller.contains("gerenciarSessoes.revogarTodas("));
        assertFalse(controller.contains("EntityManager"));
        assertFalse(controller.contains("SessaoEntity"));
        assertFalse(controller.contains("UsuarioEntity"));
        assertTrue(Files.exists(ROOT.resolve("infrastructure/persistence/adapter/GerenciarSessoesJpaAdapter.java")));
    }

    @Test
    void sessionManagementUseCaseAndModelDoNotDependOnFrameworks() throws Exception {
        String useCase = Files.readString(ROOT.resolve("application/usecase/GerenciarSessoes.java"));
        String model = Files.readString(ROOT.resolve("application/model/SessaoUsuarioResumo.java"));
        assertFalse(useCase.contains("org.springframework"));
        assertFalse(useCase.contains("jakarta.persistence"));
        assertFalse(model.contains("org.springframework"));
        assertFalse(model.contains("jakarta.persistence"));
    }

    @Test
    void googleLoginControllerDelegatesToUseCaseAndApplicationTypesAreFrameworkFree() throws Exception {
        String controller = Files.readString(ROOT.resolve("infrastructure/web/controller/GoogleIdentityController.java"));
        String useCase = Files.readString(ROOT.resolve("application/usecase/AutenticarUsuarioGoogle.java"));
        String model = Files.readString(ROOT.resolve("application/model/IdentidadeGoogleVerificada.java"));
        assertTrue(controller.contains("autenticarGoogle.executar("));
        assertFalse(controller.contains("google.login("));
        assertFalse(useCase.contains("org.springframework"));
        assertFalse(useCase.contains("jakarta.persistence"));
        assertFalse(model.contains("org.springframework"));
        assertFalse(model.contains("jakarta.persistence"));
    }

    @Test
    void employeePortalControllerDelegatesEveryReadAndDoesNotExposeJpaEntities() throws Exception {
        String controller = Files.readString(ROOT.resolve("infrastructure/web/controller/ColaboradorController.java"));
        String useCase = Files.readString(ROOT.resolve("application/usecase/ConsultarPortalColaborador.java"));
        assertTrue(controller.contains("consultarPortalColaborador.perfil("));
        assertTrue(controller.contains("consultarPortalColaborador.ponto("));
        assertTrue(controller.contains("consultarPortalColaborador.folhas("));
        assertTrue(controller.contains("consultarPortalColaborador.demonstrativo("));
        assertFalse(controller.contains("EntityManager"));
        assertFalse(controller.contains("RhFuncionarioEntity"));
        assertFalse(controller.contains("RhFolhaEntity"));
        assertFalse(useCase.contains("org.springframework"));
        assertFalse(useCase.contains("jakarta.persistence"));
        assertTrue(Files.exists(ROOT.resolve("infrastructure/persistence/adapter/PortalColaboradorJpaReadAdapter.java")));
    }

    @Test
    void dataQualityControllerDelegatesDiagnosticAndUseCaseHasNoFrameworkDependencies() throws Exception {
        String controller = Files.readString(ROOT.resolve("infrastructure/web/controller/QualidadeDadosController.java"));
        String useCase = Files.readString(ROOT.resolve("application/usecase/DiagnosticarQualidadeDados.java"));
        assertTrue(controller.contains("diagnosticarQualidadeDados.executar("));
        assertFalse(controller.contains("EntityManager"));
        assertFalse(controller.contains("createQuery("));
        assertFalse(useCase.contains("org.springframework"));
        assertFalse(useCase.contains("jakarta.persistence"));
        assertTrue(Files.exists(ROOT.resolve("infrastructure/persistence/adapter/QualidadeDadosJpaReadAdapter.java")));
    }

    @Test
    void measurementHistoryAndAttachmentMetadataDelegateWithoutJpa() throws Exception {
        String controller = Files.readString(ROOT.resolve("infrastructure/web/controller/MedicaoFisicaController.java"));
        String history = controller.substring(controller.indexOf("public List<MedicaoFisicaHistoricoEvento> history"), controller.indexOf("@GetMapping(\"/{id}/anexos\")"));
        String attachments = controller.substring(controller.indexOf("public List<MedicaoFisicaAnexoResumo> attachments"), controller.indexOf("@PostMapping(value="));
        assertTrue(history.contains("consultarDetalhesMedicao.historico("));
        assertFalse(history.contains("em.create"));
        assertFalse(history.contains("own("));
        assertTrue(attachments.contains("consultarDetalhesMedicao.anexos("));
        assertFalse(attachments.contains("em.create"));
        assertFalse(attachments.contains("own("));
        assertTrue(Files.exists(ROOT.resolve("infrastructure/persistence/adapter/MedicaoFisicaDetalhesJpaReadAdapter.java")));
    }
}
