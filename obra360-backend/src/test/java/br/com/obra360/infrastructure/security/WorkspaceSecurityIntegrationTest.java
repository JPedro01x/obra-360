package br.com.obra360.infrastructure.security;

import br.com.obra360.domain.entity.*;
import br.com.obra360.domain.repository.*;
import br.com.obra360.infrastructure.persistence.entity.NotificacaoEntity;
import br.com.obra360.infrastructure.realtime.WorkspaceChangeStream;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.Clock;
import java.time.ZoneId;
import java.util.Map;
import java.util.List;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.hamcrest.Matchers.*;

@SpringBootTest(properties = {
    "obra360.security.requests-per-minute=10000","DOCUMENT_STORAGE=local","AI_ENABLED=false","EMAIL_ENABLED=false","GOOGLE_CLIENT_ID=","SEFAZ_ENABLED=false",
    "spring.jpa.properties.hibernate.dialect=org.hibernate.dialect.H2Dialect",
    "spring.datasource.url=jdbc:h2:mem:workspace_migrations;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
    "spring.flyway.enabled=true",
    "obra360.storage.directory=${java.io.tmpdir}/obra360-test-documents-${random.uuid}",
    "spring.jpa.hibernate.ddl-auto=validate"
})
@ActiveProfiles("dev")
@AutoConfigureMockMvc
@Transactional
class WorkspaceSecurityIntegrationTest {
    @Autowired MockMvc mvc;
    @Autowired EntityManager em;
    @Autowired ObjectMapper json;
    @Autowired PasswordEncoder encoder;
    @Autowired JwtService jwt;
    @Autowired br.com.obra360.application.port.out.UnidadeImobiliariaReadPort unidadeImobiliariaReadPort;
    @Autowired br.com.obra360.application.port.out.VendasImobiliariasPort vendasImobiliariasPort;
    @Autowired br.com.obra360.application.port.out.ContratoServicoPort contratoServicoPort;
    @Autowired WorkspaceChangeStream workspaceChanges;
    @Autowired BruteForceProtectionService bruteForce;
    @Autowired br.com.obra360.application.service.RetencaoOperacionalService retention;
    private UsuarioEntity admin;
    private UsuarioEntity engineer;
    private UsuarioEntity outsider;

    @BeforeEach void setup() {
        bruteForce.registrarSucessoLogin("127.0.0.1");
        EmpresaEntity first = EmpresaEntity.builder().cnpj("00000000000001").razaoSocial("Empresa teste A").nomeFantasia("Teste A").build();
        EmpresaEntity second = EmpresaEntity.builder().cnpj("00000000000002").razaoSocial("Empresa teste B").nomeFantasia("Teste B").build();
        em.persist(first); em.persist(second);
        admin = user(first.getId(), "admin@test.invalid", "SUPER_ADMIN");
        engineer = user(first.getId(), "engineer@test.invalid", "ENGENHEIRO");
        outsider = user(second.getId(), "outside@test.invalid", "ENGENHEIRO");
        project(first.getId(), engineer.getId(), "Obra da empresa A");
        project(second.getId(), outsider.getId(), "Obra da empresa B");
        em.flush();
    }
    private UsuarioEntity user(Long company, String email, String role) {
        var user = UsuarioEntity.builder().empresaId(company).email(email).nome("Usuário de teste")
            .perfil(role).ativo(true).senhaHash(encoder.encode("SenhaDeTeste@12345")).build();
        em.persist(user); return user;
    }
    private void project(Long company, Long engineer, String name) {
        em.persist(ProjetoObraEntity.builder().empresaId(company).engenheiroResponsavelId(engineer).nome(name)
            .vgvEstimado(BigDecimal.TEN).areaTotalM2(BigDecimal.TEN).dataInicio(LocalDate.now()).dataPrevisaoFim(LocalDate.now().plusDays(10)).build());
    }
    @Test void sendingTeamMessageCreatesUnreadNotificationOnlyForRecipient() throws Exception {
        mvc.perform(post("/api/v1/workspace/chat/mensagens").header("Authorization",token(admin))
                .contentType("application/json").content(json.writeValueAsString(Map.of(
                    "destinatarioId",engineer.getId(),"conteudo","Mensagem privada de teste"))))
            .andExpect(status().isCreated());

        mvc.perform(get("/api/v1/workspace/notificacoes?page=0").header("Authorization",token(engineer)))
            .andExpect(status().isOk()).andExpect(jsonPath("$.naoLidas").value(1))
            .andExpect(jsonPath("$.items.length()").value(1))
            .andExpect(jsonPath("$.items[0].mensagem",containsString("Nova mensagem de")))
            .andExpect(jsonPath("$.items[0].mensagem",not(containsString("Mensagem privada de teste"))));

        mvc.perform(get("/api/v1/workspace/notificacoes?page=0").header("Authorization",token(admin)))
            .andExpect(status().isOk()).andExpect(jsonPath("$.naoLidas").value(0));
        mvc.perform(get("/api/v1/workspace/notificacoes?page=0").header("Authorization",token(outsider)))
            .andExpect(status().isOk()).andExpect(jsonPath("$.naoLidas").value(0));
    }

    @Test void archivedDocumentListingIsPaginatedAndScopedToCompany() throws Exception {
        Long ownProject = em.createQuery("select p.id from ProjetoObraEntity p where p.empresaId=:company and p.nome=:name", Long.class)
            .setParameter("company", admin.getEmpresaId()).setParameter("name", "Obra da empresa A").getSingleResult();
        Long foreignProject = em.createQuery("select p.id from ProjetoObraEntity p where p.empresaId=:company", Long.class)
            .setParameter("company", outsider.getEmpresaId()).getSingleResult();
        em.persist(DocumentoProjetoEntity.builder().projetoObraId(ownProject).titulo("Prancha arquivada")
            .tipoDocumento("MEMORIAL_PDF").nomeArquivo("prancha.pdf").urlArmazenamento("arquivo-local")
            .hashArquivoSha256("0".repeat(64)).versao(1).arquivado(true).build());
        em.persist(DocumentoProjetoEntity.builder().projetoObraId(foreignProject).titulo("Documento estrangeiro")
            .tipoDocumento("MEMORIAL_PDF").nomeArquivo("outro.pdf").urlArmazenamento("arquivo-local")
            .hashArquivoSha256("1".repeat(64)).versao(1).arquivado(true).build());
        em.flush();

        mvc.perform(get("/api/v1/workspace/arquivados/documentos?page=0").header("Authorization", token(admin)))
            .andExpect(status().isOk()).andExpect(jsonPath("$.items.length()").value(1))
            .andExpect(jsonPath("$.items[0].nome").value("Prancha arquivada"))
            .andExpect(jsonPath("$.hasNext").value(false));
        mvc.perform(get("/api/v1/workspace/arquivados/documentos?page=-1").header("Authorization", token(admin)))
            .andExpect(status().isBadRequest());
    }
    // Financial effective dates follow the service business day, even on UTC CI runners.
    static LocalDate financialToday(Clock clock) {
        return LocalDate.now(clock.withZone(ZoneId.of("America/Sao_Paulo")));
    }
    private LocalDate financialToday() { return financialToday(Clock.systemUTC()); }

    private String token(UsuarioEntity user) { return "Bearer " + jwt.issue(user); }

    @Test void realEstateUnitReadUsesTenantAndPreservesJsonContract() throws Exception {
        Long ownProject = em.createQuery("select p.id from ProjetoObraEntity p where p.empresaId=:company and p.nome=:name", Long.class)
            .setParameter("company", admin.getEmpresaId()).setParameter("name", "Obra da empresa A").getSingleResult();
        Long foreignProject = em.createQuery("select p.id from ProjetoObraEntity p where p.empresaId=:company", Long.class)
            .setParameter("company", outsider.getEmpresaId()).getSingleResult();
        em.persist(UnidadeImobiliariaEntity.builder().projetoObraId(ownProject).codigoUnidade("A-101")
            .areaPrivativaM2(new BigDecimal("72.5000")).valorTabela(new BigDecimal("450000.00")).build());
        em.flush();

        var ownUnits = unidadeImobiliariaReadPort.listarPorProjeto(admin.getEmpresaId(), ownProject);
        Assertions.assertEquals(1, ownUnits.size());
        Assertions.assertEquals("A-101", ownUnits.getFirst().codigoUnidade());
        Assertions.assertEquals("DISPONIVEL", ownUnits.getFirst().statusVenda());
        Assertions.assertTrue(unidadeImobiliariaReadPort.listarPorProjeto(admin.getEmpresaId(), foreignProject).isEmpty());

        var created = vendasImobiliariasPort.cadastrarUnidade(admin.getEmpresaId(), new br.com.obra360.application.model.NovaUnidadeImobiliaria(
            ownProject, null, "A-102", new BigDecimal("68.0000"), new BigDecimal("425000.00"), null, "SAC", "IPCA"));
        var opened = vendasImobiliariasPort.abrirGarantia(admin.getEmpresaId(), new br.com.obra360.application.model.NovaGarantiaPosVenda(
            created.id(), engineer.getId(), null, "Umidade na parede", "INFILTRACAO"));
        Assertions.assertTrue(opened.codigoChamado().startsWith("GAR-"));
        Assertions.assertEquals("ABERTO", opened.statusChamado());
        Assertions.assertEquals(1, vendasImobiliariasPort.listarGarantias(admin.getEmpresaId(), created.id()).size());

        var foreignUnit = vendasImobiliariasPort.cadastrarUnidade(outsider.getEmpresaId(), new br.com.obra360.application.model.NovaUnidadeImobiliaria(
            foreignProject, null, "B-201", new BigDecimal("70.0000"), new BigDecimal("400000.00"), null, null, null));
        Assertions.assertThrows(org.springframework.web.server.ResponseStatusException.class,
            () -> vendasImobiliariasPort.listarGarantias(admin.getEmpresaId(), foreignUnit.id()));
        mvc.perform(get("/api/v1/unidades-imobiliarias/projeto/{id}", ownProject).header("Authorization", token(admin)))
            .andExpect(status().isForbidden()); // A regra atual do SecurityConfig mantém endpoints fora de /workspace fechados.
    }

    @Test void serviceContractsPersistWithinTenantAndRejectForeignReferences() throws Exception {
        Long ownProject = em.createQuery("select p.id from ProjetoObraEntity p where p.empresaId=:company and p.nome=:name", Long.class)
            .setParameter("company", admin.getEmpresaId()).setParameter("name", "Obra da empresa A").getSingleResult();
        Long foreignProject = em.createQuery("select p.id from ProjetoObraEntity p where p.empresaId=:company", Long.class)
            .setParameter("company", outsider.getEmpresaId()).getSingleResult();
        var supplier = FornecedorB2BEntity.builder().empresaId(admin.getEmpresaId()).cnpj("55555555000155")
            .razaoSocial("Fornecedor de serviço").categoriaFornecimento("SERVICOS").statusHomologacao("HOMOLOGADO")
            .scoreReputacao(new BigDecimal("4.50")).build();
        em.persist(supplier); em.flush();

        var input = new br.com.obra360.application.model.NovoContratoServico(ownProject, supplier.getId(), "CT-A-001",
            new BigDecimal("80000.00"), new BigDecimal("5.00"), 48, null, LocalDate.now(), LocalDate.now().plusDays(60));
        var created = contratoServicoPort.cadastrar(admin.getEmpresaId(), input);
        Assertions.assertEquals(admin.getEmpresaId(), created.empresaId());
        Assertions.assertEquals("CT-A-001", created.numeroContrato());
        Assertions.assertEquals(1, contratoServicoPort.listarPorProjeto(admin.getEmpresaId(), ownProject).size());
        Assertions.assertTrue(contratoServicoPort.listarPorProjeto(admin.getEmpresaId(), foreignProject).isEmpty());
        Assertions.assertThrows(org.springframework.web.server.ResponseStatusException.class,
            () -> contratoServicoPort.cadastrar(admin.getEmpresaId(), new br.com.obra360.application.model.NovoContratoServico(
                foreignProject, supplier.getId(), "CT-FOREIGN", BigDecimal.ONE, null, null, null, LocalDate.now(), LocalDate.now())));
        mvc.perform(get("/api/v1/contratos").header("Authorization", token(admin))).andExpect(status().isForbidden());
    }

    @Test void persistentRefreshCookieSurvivesRenewalAndCannotReviveRevokedSessions() throws Exception {
        String loginBody=json.writeValueAsString(Map.of("email",admin.getEmail(),"senha","SenhaDeTeste@12345"));
        var login=mvc.perform(post("/api/v1/auth/login").contentType("application/json").content(loginBody))
            .andExpect(status().isOk()).andReturn();
        var firstCookie=login.getResponse().getCookie("obra360_refresh");
        Assertions.assertNotNull(firstCookie);
        Assertions.assertTrue(firstCookie.isHttpOnly());
        Assertions.assertTrue(login.getResponse().getHeader("Set-Cookie").contains("SameSite=Strict"));
        Assertions.assertEquals(30*24*60*60,firstCookie.getMaxAge());

        var renewed=mvc.perform(post("/api/v1/auth/renovar").cookie(firstCookie))
            .andExpect(status().isOk()).andExpect(jsonPath("$.token").isNotEmpty()).andReturn();
        var rotated=renewed.getResponse().getCookie("obra360_refresh");
        Assertions.assertNotNull(rotated);
        Assertions.assertEquals(firstCookie.getValue(),rotated.getValue());
        String access="Bearer "+json.readTree(renewed.getResponse().getContentAsString()).get("token").asText();
        mvc.perform(get("/api/v1/workspace/sessao").header("Authorization",access)).andExpect(status().isOk());
        mvc.perform(delete("/api/v1/workspace/minhas-sessoes").header("Authorization",access)).andExpect(status().isNoContent());
        mvc.perform(post("/api/v1/auth/renovar").cookie(rotated)).andExpect(status().isUnauthorized())
            .andExpect(header().string("Set-Cookie",containsString("Max-Age=0")));
    }

    @Test void physicalMeasurementListKeepsTenantBoundaryPagingAndEmptyProjectSemantics() throws Exception {
        Long projectId = ownProject();
        var stage = EtapaCronogramaEntity.builder().projetoObraId(projectId).nomeEtapa("Fundação")
            .ordemExecucao(1).dataInicioPrevista(LocalDate.now()).dataFimPrevista(LocalDate.now().plusDays(5))
            .percentualExecutado(new BigDecimal("10.00")).build();
        em.persist(stage);
        em.persist(MedicaoFisicaEntity.builder().empresaId(admin.getEmpresaId()).projetoObraId(projectId)
            .etapaCronogramaId(stage.getId()).competencia(LocalDate.now()).descricao("Concretagem medida")
            .quantidade(new BigDecimal("12.5000")).unidade("m3").percentualAnterior(new BigDecimal("0.00"))
            .percentualMedido(new BigDecimal("10.00")).valorMedido(new BigDecimal("2500.00"))
            .status("EM_MEDICAO").criadoPor(admin.getId()).build());
        em.flush();

        mvc.perform(get("/api/v1/workspace/medicoes").param("projetoObraId", projectId.toString()).param("page", "0")
                .header("Authorization", token(admin)))
            .andExpect(status().isOk()).andExpect(jsonPath("$.total").value(1)).andExpect(jsonPath("$.page").value(0))
            .andExpect(jsonPath("$.size").value(25)).andExpect(jsonPath("$.items[0].descricao").value("Concretagem medida"));

        var emptyProject = ProjetoObraEntity.builder().empresaId(admin.getEmpresaId()).engenheiroResponsavelId(engineer.getId())
            .nome("Obra sem medições").vgvEstimado(BigDecimal.TEN).areaTotalM2(BigDecimal.TEN)
            .dataInicio(LocalDate.now()).dataPrevisaoFim(LocalDate.now().plusDays(10)).build();
        em.persist(emptyProject); em.flush();
        mvc.perform(get("/api/v1/workspace/medicoes").param("projetoObraId", emptyProject.getId().toString())
                .header("Authorization", token(engineer)))
            .andExpect(status().isOk()).andExpect(jsonPath("$.total").value(0)).andExpect(jsonPath("$.items.length()").value(0));

        Long foreignProject = em.createQuery("select p.id from ProjetoObraEntity p where p.empresaId=:t", Long.class)
            .setParameter("t", outsider.getEmpresaId()).getSingleResult();
        mvc.perform(get("/api/v1/workspace/medicoes").param("projetoObraId", foreignProject.toString())
                .header("Authorization", token(admin))).andExpect(status().isNotFound());
        mvc.perform(get("/api/v1/workspace/medicoes").param("projetoObraId", projectId.toString())
                .header("Authorization", token(outsider))).andExpect(status().isNotFound());

        var warehouse = user(admin.getEmpresaId(), "measurement-warehouse@test.invalid", "ALMOXARIFE");
        mvc.perform(get("/api/v1/workspace/medicoes").param("projetoObraId", projectId.toString())
                .header("Authorization", token(warehouse))).andExpect(status().isForbidden());
    }

    private com.fasterxml.jackson.databind.JsonNode gestion(String path,Object body,UsuarioEntity actor,int expected) throws Exception {
        var response=mvc.perform(post("/api/v1/workspace/gestao"+path).header("Authorization",token(actor)).contentType("application/json").content(json.writeValueAsString(body))).andExpect(status().is(expected)).andReturn();em.flush();
        return json.readTree(response.getResponse().getContentAsString());
    }
    @Test void budgetRevisionsPaymentsReversalsAndReconciliationRemainConsistent() throws Exception {
        Long project=ownProject();
        Long budget=gestion("/orcamentos",Map.of("projetoObraId",project,"valorAprovado",1000,"justificativa","Investimento inicial conferido"),admin,201).get("id").asLong();
        gestion("/orcamentos/"+budget+"/aprovar",Map.of("versao",0),admin,200);
        Long title=gestion("/titulos",Map.of("projetoObraId",project,"tipo","PAGAR","categoria","SERVICOS","descricao","Serviço contratado","contraparte","Fornecedor teste","valor",300,"vencimento",financialToday()),admin,201).get("id").asLong();
        var payload=Map.of("versao",0,"valor",100,"data",financialToday(),"conta","CAIXA-01","observacao","Comprovante conferido","chave",java.util.UUID.randomUUID().toString());
        Long payment=gestion("/titulos/"+title+"/baixar",payload,admin,200).get("id").asLong();
        Long repeated=gestion("/titulos/"+title+"/baixar",payload,admin,200).get("id").asLong();org.junit.jupiter.api.Assertions.assertEquals(payment,repeated);
        var line=Map.of("identificador","BANCO-01","data",financialToday(),"descricao","Pagamento conferido","valor",-100);
        gestion("/extrato/importar",Map.of("projetoObraId",project,"conta","CAIXA-01","linhas",List.of(line)),admin,200);
        gestion("/extrato/importar",Map.of("projetoObraId",project,"conta","CAIXA-01","linhas",List.of(line)),admin,200);
        var bank=em.createQuery("select e from ExtratoBancarioEntity e where e.empresaId=:t",ExtratoBancarioEntity.class).setParameter("t",admin.getEmpresaId()).getSingleResult();
        gestion("/extrato/"+bank.getId()+"/conciliar",Map.of("versao",0,"baixaId",payment),admin,200);
        mvc.perform(get("/api/v1/workspace/gestao/resumo/"+project).header("Authorization",token(admin))).andExpect(status().isOk()).andExpect(jsonPath("$.investimentoAprovado").value(1000)).andExpect(jsonPath("$.despesasComprometidas").value(300)).andExpect(jsonPath("$.pagamentosRegistrados").value(100)).andExpect(jsonPath("$.saldoPagar").value(200)).andExpect(jsonPath("$.saldoOrcamento").value(700));
        gestion("/baixas/"+payment+"/estornar",Map.of("versao",0,"justificativa","Correção de pagamento registrado"),admin,409);
        gestion("/extrato/"+bank.getId()+"/conciliar",Map.of("versao",bank.getVersao()),admin,200);
        var b=em.find(BaixaFinanceiraEntity.class,payment);gestion("/baixas/"+payment+"/estornar",Map.of("versao",b.getVersao(),"justificativa","Correção de pagamento registrado"),admin,200);
        org.junit.jupiter.api.Assertions.assertEquals(0,em.find(TituloFinanceiroEntity.class,title).getBaixado().signum());
        Long revision=gestion("/orcamentos",Map.of("projetoObraId",project,"valorAprovado",1500,"justificativa","Revisão autorizada do investimento"),admin,201).get("id").asLong();
        gestion("/orcamentos/"+revision+"/aprovar",Map.of("versao",0),admin,200);org.junit.jupiter.api.Assertions.assertEquals("SUBSTITUIDO",em.find(OrcamentoObraEntity.class,budget).getSituacao());
    }
    @Test void financialApiRejectsUnauthorizedForeignOverpaymentsAndFutureActualDates() throws Exception {
        var finance=user(admin.getEmpresaId(),"financial-ledger@test.invalid","FINANCEIRO");var outsideAdmin=user(outsider.getEmpresaId(),"outside-ledger@test.invalid","SUPER_ADMIN");
        var payload=Map.of("projetoObraId",ownProject(),"tipo","PAGAR","categoria","TAXAS","descricao","Taxa de teste","contraparte","Prestador","valor",50,"vencimento",financialToday());
        gestion("/titulos",payload,engineer,403);gestion("/titulos",payload,outsideAdmin,404);
        Long id=gestion("/titulos",payload,finance,201).get("id").asLong();
        var payment=new java.util.HashMap<String,Object>(Map.of("versao",0,"valor",51,"data",financialToday(),"conta","BANCO","observacao","Comprovante teste","chave",java.util.UUID.randomUUID().toString()));
        gestion("/titulos/"+id+"/baixar",payment,finance,409);payment.put("valor",20);payment.put("data",financialToday().plusDays(1));gestion("/titulos/"+id+"/baixar",payment,finance,400);
        mvc.perform(get("/api/v1/workspace/gestao/registros/titulos").header("Authorization",token(engineer))).andExpect(status().isForbidden());
        var warehouse=user(admin.getEmpresaId(),"warehouse-ledger@test.invalid","ALMOXARIFE");
        mvc.perform(get("/api/v1/workspace/gestao/registros/titulos").header("Authorization",token(warehouse))).andExpect(status().isForbidden());
    }
    private Long multiOrder(Map<String,Long> flow) throws Exception {
        Long supplier=em.find(ContratoServicoEntity.class,flow.get("contract")).getFornecedorB2bId();
        return gestion("/pedidos",Map.of("projetoObraId",flow.get("project"),"fornecedorB2bId",supplier,"justificativa","Reposição conforme planejamento","referenciaProposta","PROPOSTA-TESTE","vencimento",LocalDate.now().plusDays(10),"itens",List.of(Map.of("itemEstoqueId",flow.get("item"),"quantidade",10,"valorUnitario",5))),admin,201).get("id").asLong();
    }
    @Test void retentionDryRunAndExecutionOnlyAffectOldExpiredTokensOfTheChosenCompany() {
        var old=new SessaoEntity();old.setId(java.util.UUID.randomUUID().toString());old.setUsuarioId(admin.getId());old.setCriadoEm(java.time.OffsetDateTime.now().minusDays(200));old.setExpiraEm(java.time.OffsetDateTime.now().minusDays(120));em.persist(old);
        var valid=new SessaoEntity();valid.setId(java.util.UUID.randomUUID().toString());valid.setUsuarioId(admin.getId());valid.setCriadoEm(java.time.OffsetDateTime.now());valid.setExpiraEm(java.time.OffsetDateTime.now().plusHours(1));em.persist(valid);
        var foreign=new SessaoEntity();foreign.setId(java.util.UUID.randomUUID().toString());foreign.setUsuarioId(outsider.getId());foreign.setCriadoEm(old.getCriadoEm());foreign.setExpiraEm(old.getExpiraEm());em.persist(foreign);em.flush();
        var preview=retention.clean(admin.getEmpresaId(),90,false);org.junit.jupiter.api.Assertions.assertEquals(1,preview.get("SessaoEntity"));org.junit.jupiter.api.Assertions.assertNotNull(em.find(SessaoEntity.class,old.getId()));
        retention.clean(admin.getEmpresaId(),90,true);em.flush();em.clear();
        org.junit.jupiter.api.Assertions.assertNull(em.find(SessaoEntity.class,old.getId()));org.junit.jupiter.api.Assertions.assertNotNull(em.find(SessaoEntity.class,valid.getId()));org.junit.jupiter.api.Assertions.assertNotNull(em.find(SessaoEntity.class,foreign.getId()));
    }
    @Test void exportJobsRequireAdministratorAndPasswordConfirmation() throws Exception {
        mvc.perform(get("/api/v1/workspace/exportacoes").header("Authorization",token(engineer))).andExpect(status().isForbidden());
        mvc.perform(post("/api/v1/workspace/exportacoes").header("Authorization",token(admin)).contentType("application/json").content("{\"senha\":\"Senha incorreta\"}")).andExpect(status().isBadRequest());
        mvc.perform(get("/api/v1/workspace/exportacoes").header("Authorization",token(admin))).andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(0));
    }
    @Test void accountingExportIsPrivateAndLegalWorkflowsRemainDisabled() throws Exception {
        Long employee=hrEmployee();Long payroll=rh("folhas",Map.of("competencia",java.time.YearMonth.now().toString())).get("id").asLong();
        mvc.perform(get("/api/v1/workspace/rh/trabalhista/preparacao").header("Authorization",token(admin))).andExpect(status().isOk()).andExpect(jsonPath("$.calculosLegaisAtivos").value(false)).andExpect(jsonPath("$.envioEsocialAtivo").value(false));
        mvc.perform(get("/api/v1/workspace/rh/trabalhista/preparacao").header("Authorization",token(engineer))).andExpect(status().isForbidden());
        mvc.perform(post("/api/v1/workspace/rh/trabalhista/exportar-folha").header("Authorization",token(admin)).contentType("application/json").content(json.writeValueAsString(Map.of("folhaId",payroll,"confirmacao","EXPORTAR")))).andExpect(status().isConflict());
        rh("lancamentos",Map.of("folhaId",payroll,"funcionarioId",employee,"codigo","SALARIO","descricao","Lançamento conferido","natureza","PROVENTO","valor",1000));
        em.flush();var h=em.find(RhFolhaEntity.class,payroll);
        mvc.perform(post("/api/v1/workspace/rh/folhas/"+payroll+"/fechar").header("Authorization",token(admin)).contentType("application/json").content(json.writeValueAsString(Map.of("versao",h.getVersao())))).andExpect(status().isOk());
        mvc.perform(post("/api/v1/workspace/rh/trabalhista/exportar-folha").header("Authorization",token(admin)).contentType("application/json").content(json.writeValueAsString(Map.of("folhaId",payroll,"confirmacao","EXPORTAR")))).andExpect(status().isOk()).andExpect(header().string("Cache-Control","no-store")).andExpect(content().string(containsString("Lançamento conferido"))).andExpect(content().string(not(containsString("senhaHash"))));
        var outsideAdmin=user(outsider.getEmpresaId(),"outside-rh-export@test.invalid","SUPER_ADMIN");
        mvc.perform(post("/api/v1/workspace/rh/trabalhista/exportar-folha").header("Authorization",token(outsideAdmin)).contentType("application/json").content(json.writeValueAsString(Map.of("folhaId",payroll,"confirmacao","EXPORTAR")))).andExpect(status().isNotFound());
    }
    @Test void multiItemPurchasesRequireSeparateApprovalsAndTrackPartialReceiptsAndReturns() throws Exception {
        var flow=workflow();Long id=multiOrder(flow);var p=em.find(PedidoMateriaisEntity.class,id);
        gestion("/pedidos/"+id+"/aprovar",Map.of("versao",p.getVersao(),"alcada","GESTAO"),admin,200);
        gestion("/pedidos/"+id+"/aprovar",Map.of("versao",p.getVersao(),"alcada","FINANCEIRO"),admin,409);
        var finance=user(admin.getEmpresaId(),"multi-finance@test.invalid","FINANCEIRO");gestion("/pedidos/"+id+"/aprovar",Map.of("versao",p.getVersao(),"alcada","FINANCEIRO"),finance,200);
        gestion("/pedidos/"+id+"/emitir",Map.of("versao",p.getVersao()),admin,200);
        org.junit.jupiter.api.Assertions.assertNotNull(p.getTituloId());
        var item=em.createQuery("select i from ItemPedidoMateriaisEntity i where i.pedidoId=:id",ItemPedidoMateriaisEntity.class).setParameter("id",id).getSingleResult();
        var receipt=Map.of("versao",p.getVersao(),"chave",java.util.UUID.randomUUID().toString(),"observacao","Primeira entrega conferida","itens",List.of(Map.of("itemId",item.getId(),"quantidade",4)));
        Long event=gestion("/pedidos/"+id+"/receber",receipt,admin,200).get("id").asLong();
        org.junit.jupiter.api.Assertions.assertEquals(event,gestion("/pedidos/"+id+"/receber",receipt,admin,200).get("id").asLong());
        org.junit.jupiter.api.Assertions.assertEquals("PARCIAL",p.getSituacao());
        org.junit.jupiter.api.Assertions.assertEquals(0,em.find(ItemEstoqueEntity.class,flow.get("item")).getQuantidadeAtual().compareTo(new BigDecimal("14")));
        gestion("/pedidos/"+id+"/receber",Map.of("versao",p.getVersao(),"chave",java.util.UUID.randomUUID().toString(),"observacao","Entrega além do saldo","itens",List.of(Map.of("itemId",item.getId(),"quantidade",7))),admin,409);
        gestion("/pedidos/"+id+"/receber",Map.of("versao",p.getVersao(),"chave",java.util.UUID.randomUUID().toString(),"observacao","Segunda entrega conferida","itens",List.of(Map.of("itemId",item.getId(),"quantidade",6))),admin,200);
        org.junit.jupiter.api.Assertions.assertEquals("RECEBIDO",p.getSituacao());
        var returned=gestion("/pedidos/"+id+"/devolver",Map.of("versao",p.getVersao(),"chave",java.util.UUID.randomUUID().toString(),"observacao","Devolução por avaria conferida","itens",List.of(Map.of("itemId",item.getId(),"quantidade",2))),admin,200);
        var credit=em.find(TituloFinanceiroEntity.class,returned.get("creditoId").asLong());org.junit.jupiter.api.Assertions.assertEquals("RECEBER",credit.getTipo());org.junit.jupiter.api.Assertions.assertEquals(0,credit.getValor().compareTo(BigDecimal.TEN));
        mvc.perform(get("/api/v1/workspace/gestao/resumo/"+flow.get("project")).header("Authorization",token(admin))).andExpect(status().isOk()).andExpect(jsonPath("$.creditosDevolucao").value(10)).andExpect(jsonPath("$.despesasLiquidasComprometidas").value(40));
        org.junit.jupiter.api.Assertions.assertEquals(0,em.find(ItemEstoqueEntity.class,flow.get("item")).getQuantidadeAtual().compareTo(new BigDecimal("18")));
        gestion("/pedidos/"+id+"/cancelar",Map.of("versao",p.getVersao()),admin,409);
    }
    @Test void projectDetailsShowPersistedLinksAndProtectPersonnelAndOtherTenants() throws Exception {
        var flow=workflow();Long employeeId=hrEmployee();var employee=em.find(RhFuncionarioEntity.class,employeeId);
        employee.setProjetoObraId(flow.get("project"));employee.setEquipeId(flow.get("team"));em.flush();
        create("/modelador/modelos",Map.of("projetoObraId",flow.get("project"),"nome","Planta vinculada"));
        create("/cronograma",Map.of("projetoObraId",flow.get("project"),"nomeEtapa","Fundação","ordemExecucao",1,"dataInicioPrevista",LocalDate.now(),"dataFimPrevista",LocalDate.now().plusDays(10)));
        var response=mvc.perform(get("/api/v1/workspace/detalhes/projetos/"+flow.get("project")).header("Authorization",token(admin)))
            .andExpect(status().isOk()).andExpect(jsonPath("$.registro.id").value(flow.get("project")))
            .andExpect(jsonPath("$.secoes[?(@.key=='equipes')].total",contains(1)))
            .andExpect(jsonPath("$.secoes[?(@.key=='membros')].total",contains(1)))
            .andExpect(jsonPath("$.secoes[?(@.key=='plantas')].total",contains(1))).andReturn().getResponse().getContentAsString();
        org.junit.jupiter.api.Assertions.assertFalse(response.contains("salarioBase"));
        org.junit.jupiter.api.Assertions.assertFalse(response.contains(employee.getCpf()));
        org.junit.jupiter.api.Assertions.assertFalse(response.contains("senhaHash"));
        mvc.perform(get("/api/v1/workspace/detalhes/projetos/"+flow.get("project")).header("Authorization",token(outsider))).andExpect(status().isNotFound());
        mvc.perform(get("/api/v1/workspace/detalhes/projetos/"+flow.get("project")).header("Authorization",token(engineer)))
            .andExpect(status().isOk()).andExpect(jsonPath("$.secoes[?(@.key=='contratos')]").isEmpty()).andExpect(jsonPath("$.secoes[?(@.key=='clientes')]").isEmpty());
        mvc.perform(get("/api/v1/workspace/detalhes/contratos/"+flow.get("contract")).header("Authorization",token(engineer))).andExpect(status().isForbidden());
    }
    @Test void relatedDetailsAreScopedAndTheirSectionsArePaginated() throws Exception {
        var flow=workflow();Long supplier=em.find(ContratoServicoEntity.class,flow.get("contract")).getFornecedorB2bId();
        for(var entry:Map.of("equipes",flow.get("team"),"contratos",flow.get("contract"),"ordens",flow.get("order"),"fornecedores",supplier,"estoque",flow.get("item")).entrySet())
            mvc.perform(get("/api/v1/workspace/detalhes/"+entry.getKey()+"/"+entry.getValue()).header("Authorization",token(admin))).andExpect(status().isOk());
        for(int i=0;i<11;i++)em.persist(EquipeTrabalhoEntity.builder().projetoObraId(flow.get("project")).liderEncarregadoId(engineer.getId()).nomeEquipe("Equipe extra "+i).especialidade("ALVENARIA").quantidadeOperarios(1).build());
        em.flush();
        mvc.perform(get("/api/v1/workspace/detalhes/projetos/"+flow.get("project")+"?secao=equipes&page=1").header("Authorization",token(admin)))
            .andExpect(status().isOk()).andExpect(jsonPath("$.secoes[?(@.key=='equipes')].total",contains(12)))
            .andExpect(jsonPath("$.secoes[?(@.key=='equipes')].page",contains(1)));
        mvc.perform(get("/api/v1/workspace/detalhes/projetos/"+flow.get("project")+"?page=-1").header("Authorization",token(admin))).andExpect(status().isBadRequest());
    }
    @Test void projectSetupPersistsMaterialPlanAndReturnsDates() throws Exception {
        Long id=ownProject();
        String path="/api/v1/workspace/projetos/"+id+"/configuracao";
        var material=json.writeValueAsString(Map.of("nome","Cimento CP II","quantidade",12,"unidade","sacos"));
        mvc.perform(post(path+"/materiais").header("Authorization",token(user(outsider.getEmpresaId(),"planejamento-externo@test.invalid","SUPER_ADMIN")))
            .contentType("application/json").content(material)).andExpect(status().isNotFound());
        mvc.perform(post(path+"/materiais").header("Authorization",token(admin))
            .contentType("application/json").content(material)).andExpect(status().isCreated());
        em.flush();
        em.clear();
        mvc.perform(get(path).header("Authorization",token(admin))).andExpect(status().isOk())
            .andExpect(jsonPath("$.inicio").exists())
            .andExpect(jsonPath("$.entrega").exists())
            .andExpect(jsonPath("$.materiais[0].nome").value("Cimento CP II"))
            .andExpect(jsonPath("$.materiais[0].quantidade").value(12));
        Long materialId=em.createQuery("select e.id from MaterialPlanejadoObraEntity e where e.projetoObraId=:obra",Long.class)
            .setParameter("obra",id).getSingleResult();
        mvc.perform(put(path+"/materiais/"+materialId).header("Authorization",token(admin))
            .contentType("application/json").content(json.writeValueAsString(Map.of("nome","Cimento CP III","quantidade",15,"unidade","sacos"))))
            .andExpect(status().isNoContent());
        em.flush();
        em.clear();
        mvc.perform(get(path).header("Authorization",token(admin))).andExpect(status().isOk())
            .andExpect(jsonPath("$.materiais.length()").value(1))
            .andExpect(jsonPath("$.materiais[0].nome").value("Cimento CP III"))
            .andExpect(jsonPath("$.materiais[0].quantidade").value(15));

    }

    @Test void projectConfigurationOptionsKeepTenantAssignmentAndArchivedTeamRules() throws Exception {
        Long projectId = ownProject();
        project(admin.getEmpresaId(), engineer.getId(), "Projeto de origem das equipes disponíveis");
        em.flush();
        Long sourceProjectId = em.createQuery("select p.id from ProjetoObraEntity p where p.empresaId=:tenant " +
                        "and p.nome='Projeto de origem das equipes disponíveis'", Long.class)
            .setParameter("tenant", admin.getEmpresaId()).getSingleResult();
        Long foreignProjectId = em.createQuery("select p.id from ProjetoObraEntity p where p.empresaId=:tenant", Long.class)
            .setParameter("tenant", outsider.getEmpresaId()).setMaxResults(1).getSingleResult();

        var targetTeam = EquipeTrabalhoEntity.builder().projetoObraId(projectId).liderEncarregadoId(engineer.getId())
            .nomeEquipe("Equipe do projeto atual").especialidade("ALVENARIA").quantidadeOperarios(3).build();
        var archivedTeam = EquipeTrabalhoEntity.builder().projetoObraId(projectId).liderEncarregadoId(engineer.getId())
            .nomeEquipe("Equipe arquivada").especialidade("PINTURA").quantidadeOperarios(2).arquivado(true).build();
        var sourceTeam = EquipeTrabalhoEntity.builder().projetoObraId(sourceProjectId).liderEncarregadoId(engineer.getId())
            .nomeEquipe("Equipe de outro projeto").especialidade("ELETRICA").quantidadeOperarios(4).build();
        var foreignTeam = EquipeTrabalhoEntity.builder().projetoObraId(foreignProjectId).liderEncarregadoId(outsider.getId())
            .nomeEquipe("Equipe estrangeira").especialidade("PINTURA").quantidadeOperarios(1).build();
        em.persist(targetTeam); em.persist(archivedTeam); em.persist(sourceTeam); em.persist(foreignTeam); em.flush();

        Long departmentId = rh("estrutura", Map.of("tipo", "DEPARTAMENTO", "nome", "Departamento opções", "ativo", true)).get("id").asLong();
        Long jobId = rh("estrutura", Map.of("tipo", "CARGO", "nome", "Cargo opções", "departamentoId", departmentId, "ativo", true)).get("id").asLong();
        var unassignedBody = hrEmployeeBody(departmentId, jobId);
        unassignedBody.put("matricula", "RH-OPT-01"); unassignedBody.put("cpf", "52998224725"); unassignedBody.put("email", "opcao-livre@test.invalid");
        Long unassignedId = rh("funcionarios", unassignedBody).get("id").asLong();
        var assignedBody = hrEmployeeBody(departmentId, jobId);
        assignedBody.put("matricula", "RH-OPT-02"); assignedBody.put("cpf", "11144477735"); assignedBody.put("email", "opcao-atual@test.invalid");
        assignedBody.put("projetoObraId", projectId); assignedBody.put("equipeId", targetTeam.getId());
        Long assignedId = rh("funcionarios", assignedBody).get("id").asLong();
        var elsewhereBody = hrEmployeeBody(departmentId, jobId);
        elsewhereBody.put("matricula", "RH-OPT-03"); elsewhereBody.put("cpf", "93541134780"); elsewhereBody.put("email", "opcao-outra@test.invalid");
        elsewhereBody.put("projetoObraId", sourceProjectId);
        Long elsewhereId = rh("funcionarios", elsewhereBody).get("id").asLong();

        var availableJson = json.readTree(mvc.perform(get("/api/v1/workspace/projetos/" + projectId + "/configuracao/equipes-disponiveis")
                .header("Authorization", token(admin))).andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
        Assertions.assertEquals(1, availableJson.size());
        Assertions.assertEquals(sourceTeam.getId(), availableJson.get(0).get("id").asLong());
        Assertions.assertEquals("Projeto de origem das equipes disponíveis", availableJson.get(0).get("obra").asText());

        var optionsJson = json.readTree(mvc.perform(get("/api/v1/workspace/projetos/" + projectId + "/configuracao/opcoes")
                .header("Authorization", token(admin))).andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
        var employees = optionsJson.get("funcionarios");
        Assertions.assertTrue(java.util.stream.StreamSupport.stream(employees.spliterator(), false).anyMatch(e -> e.get("id").asLong() == unassignedId && !e.get("vinculado").asBoolean()));
        Assertions.assertTrue(java.util.stream.StreamSupport.stream(employees.spliterator(), false).anyMatch(e -> e.get("id").asLong() == assignedId && e.get("vinculado").asBoolean() && e.get("equipeId").asLong() == targetTeam.getId()));
        Assertions.assertFalse(java.util.stream.StreamSupport.stream(employees.spliterator(), false).anyMatch(e -> e.get("id").asLong() == elsewhereId));
        Assertions.assertEquals(1, optionsJson.get("equipes").size());
        Assertions.assertEquals(targetTeam.getId(), optionsJson.get("equipes").get(0).get("id").asLong());

        mvc.perform(get("/api/v1/workspace/projetos/" + projectId + "/configuracao/equipes-disponiveis")
                .header("Authorization", token(outsider))).andExpect(status().isNotFound());
        mvc.perform(get("/api/v1/workspace/projetos/" + projectId + "/configuracao/opcoes")
                .header("Authorization", token(outsider))).andExpect(status().isNotFound());
        var collaborator = user(admin.getEmpresaId(), "config-options-collaborator@test.invalid", "COLABORADOR");
        mvc.perform(get("/api/v1/workspace/projetos/" + projectId + "/configuracao/equipes-disponiveis")
                .header("Authorization", token(collaborator))).andExpect(status().isForbidden());
        mvc.perform(get("/api/v1/workspace/projetos/" + projectId + "/configuracao/opcoes")
                .header("Authorization", token(collaborator))).andExpect(status().isForbidden());
    }

    @Test void projectCepLookupChecksTenantBeforeCallingExternalProvider() throws Exception {
        Long projectId = ownProject();
        Long foreignProjectId = em.createQuery("select p.id from ProjetoObraEntity p where p.empresaId=:tenant", Long.class)
            .setParameter("tenant", outsider.getEmpresaId()).setMaxResults(1).getSingleResult();

        mvc.perform(get("/api/v1/workspace/projetos/" + projectId + "/configuracao/cep/invalido")
                .header("Authorization", token(admin)))
            .andExpect(status().isBadRequest());
        mvc.perform(get("/api/v1/workspace/projetos/" + foreignProjectId + "/configuracao/cep/invalido")
                .header("Authorization", token(admin)))
            .andExpect(status().isNotFound());
    }

    @Test void plannedMaterialStoreSearchRejectsMissingMaterialAndForeignProjectBeforeProvider() throws Exception {
        Long projectId = ownProject();
        Long foreignProjectId = em.createQuery("select p.id from ProjetoObraEntity p where p.empresaId=:tenant", Long.class)
            .setParameter("tenant", outsider.getEmpresaId()).setMaxResults(1).getSingleResult();
        String search = json.writeValueAsString(Map.of("localidade", "Fortaleza"));

        mvc.perform(post("/api/v1/workspace/projetos/" + projectId + "/configuracao/materiais/999999/lojas")
                .header("Authorization", token(admin)).contentType("application/json").content(search))
            .andExpect(status().isNotFound());
        mvc.perform(post("/api/v1/workspace/projetos/" + foreignProjectId + "/configuracao/materiais/999999/lojas")
                .header("Authorization", token(admin)).contentType("application/json").content(search))
            .andExpect(status().isNotFound());
        var collaborator = user(admin.getEmpresaId(), "store-search-collaborator@test.invalid", "COLABORADOR");
        mvc.perform(post("/api/v1/workspace/projetos/" + projectId + "/configuracao/materiais/999999/lojas")
                .header("Authorization", token(collaborator)).contentType("application/json").content(search))
            .andExpect(status().isForbidden());
    }

    @Test void physicalMeasurementHistoryAndAttachmentsAreScopedToCompany() throws Exception {
        Long ownProjectId = ownProject();
        Long foreignProjectId = em.createQuery("select p.id from ProjetoObraEntity p where p.empresaId=:t", Long.class)
            .setParameter("t", outsider.getEmpresaId()).getSingleResult();
        var ownStage = EtapaCronogramaEntity.builder().projetoObraId(ownProjectId).nomeEtapa("Fundação")
            .ordemExecucao(1).dataInicioPrevista(LocalDate.now()).dataFimPrevista(LocalDate.now().plusDays(5)).build();
        var foreignStage = EtapaCronogramaEntity.builder().projetoObraId(foreignProjectId).nomeEtapa("Pintura")
            .ordemExecucao(1).dataInicioPrevista(LocalDate.now()).dataFimPrevista(LocalDate.now().plusDays(5)).build();
        em.persist(ownStage); em.persist(foreignStage); em.flush();
        var ownMeasurement = measurement(admin.getEmpresaId(), ownProjectId, ownStage.getId(), admin.getId(), "Concretagem");
        var foreignMeasurement = measurement(outsider.getEmpresaId(), foreignProjectId, foreignStage.getId(), outsider.getId(), "Pintura");
        em.persist(ownMeasurement); em.persist(foreignMeasurement); em.flush();
        em.createNativeQuery("insert into medicao_fisica_evento (empresa_id,medicao_id,usuario_id,acao,status_anterior,status_novo) values (:t,:m,:u,:a,:b,:d)")
            .setParameter("t", admin.getEmpresaId()).setParameter("m", ownMeasurement.getId()).setParameter("u", admin.getId())
            .setParameter("a", "CRIADA").setParameter("b", null).setParameter("d", "EM_MEDICAO").executeUpdate();
        em.persist(MedicaoFisicaAnexoEntity.builder().empresaId(admin.getEmpresaId()).medicaoId(ownMeasurement.getId())
            .usuarioId(admin.getId()).nomeArquivo("evidencia.pdf").arquivoKey(java.util.UUID.randomUUID().toString().replace("-", ""))
            .sha256("a".repeat(64)).mime("application/pdf").tamanho(128L).build());
        em.flush();

        mvc.perform(get("/api/v1/workspace/medicoes/" + ownMeasurement.getId() + "/historico").header("Authorization", token(admin)))
            .andExpect(status().isOk()).andExpect(jsonPath("$[0].acao").value("CRIADA"));
        mvc.perform(get("/api/v1/workspace/medicoes/" + ownMeasurement.getId() + "/anexos").header("Authorization", token(admin)))
            .andExpect(status().isOk()).andExpect(jsonPath("$[0].nomeArquivo").value("evidencia.pdf"));
        mvc.perform(get("/api/v1/workspace/medicoes/" + foreignMeasurement.getId() + "/historico").header("Authorization", token(admin)))
            .andExpect(status().isNotFound());
        mvc.perform(get("/api/v1/workspace/medicoes/" + foreignMeasurement.getId() + "/anexos").header("Authorization", token(admin)))
            .andExpect(status().isNotFound());
    }

    @Test void physicalMeasurementMutationsKeepWorkflowAuditAndTenantBoundary() throws Exception {
        Long projectId = ownProject();
        var stage = EtapaCronogramaEntity.builder().projetoObraId(projectId).nomeEtapa("Alvenaria")
            .ordemExecucao(1).dataInicioPrevista(LocalDate.now()).dataFimPrevista(LocalDate.now().plusDays(5))
            .percentualExecutado(new BigDecimal("10.00")).build();
        em.persist(stage); em.flush();
        var createBody = Map.of("projetoObraId", projectId, "etapaCronogramaId", stage.getId(), "competencia", "2026-12-01",
            "descricao", "Execução de alvenaria", "quantidade", 12, "unidade", "m2", "percentualMedido", 20, "valorMedido", 2400);
        var created = mvc.perform(post("/api/v1/workspace/medicoes").header("Authorization", token(admin))
                .contentType("application/json").content(json.writeValueAsString(createBody)))
            .andExpect(status().isCreated()).andExpect(jsonPath("$.status").value("EM_MEDICAO"))
            .andExpect(jsonPath("$.percentualAnterior").value(10)).andReturn();
        Long medicaoId = json.readTree(created.getResponse().getContentAsString()).get("id").asLong();

        mvc.perform(put("/api/v1/workspace/medicoes/" + medicaoId).header("Authorization", token(admin))
                .contentType("application/json").content(json.writeValueAsString(Map.of("descricao", "Alvenaria conferida", "quantidade", 14,
                    "unidade", "m2", "percentualMedido", 30, "valorMedido", 2800))))
            .andExpect(status().isOk()).andExpect(jsonPath("$.descricao").value("Alvenaria conferida"));
        mvc.perform(post("/api/v1/workspace/medicoes/" + medicaoId + "/aprovar").header("Authorization", token(engineer)))
            .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("APROVADO_ENGENHEIRO"));
        mvc.perform(post("/api/v1/workspace/medicoes/" + medicaoId + "/liberar").header("Authorization", token(admin)))
            .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("LIBERADO_FINANCEIRO"));
        org.junit.jupiter.api.Assertions.assertEquals(0, new BigDecimal("30.00").compareTo(
            em.find(EtapaCronogramaEntity.class, stage.getId()).getPercentualExecutado()));
        mvc.perform(get("/api/v1/workspace/medicoes/" + medicaoId + "/historico").header("Authorization", token(admin)))
            .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(4));

        Long foreignProject = em.createQuery("select p.id from ProjetoObraEntity p where p.empresaId=:t", Long.class)
            .setParameter("t", outsider.getEmpresaId()).getSingleResult();
        var foreignStage = EtapaCronogramaEntity.builder().projetoObraId(foreignProject).nomeEtapa("Pintura")
            .ordemExecucao(1).dataInicioPrevista(LocalDate.now()).dataFimPrevista(LocalDate.now().plusDays(5)).build();
        em.persist(foreignStage); em.flush();
        var foreign = measurement(outsider.getEmpresaId(), foreignProject, foreignStage.getId(), outsider.getId(), "Pintura");
        em.persist(foreign); em.flush();
        mvc.perform(post("/api/v1/workspace/medicoes/" + foreign.getId() + "/aprovar").header("Authorization", token(admin)))
            .andExpect(status().isNotFound());
    }

    @Test void physicalMeasurementAttachmentsValidatePersistDownloadAndRespectTenant() throws Exception {
        Long projectId = ownProject();
        var stage = EtapaCronogramaEntity.builder().projetoObraId(projectId).nomeEtapa("Cobertura")
            .ordemExecucao(1).dataInicioPrevista(LocalDate.now()).dataFimPrevista(LocalDate.now().plusDays(5)).build();
        em.persist(stage); em.flush();
        var measurement = measurement(admin.getEmpresaId(), projectId, stage.getId(), admin.getId(), "Telhado");
        em.persist(measurement); em.flush();
        byte[] pdf = "%PDF-1.7\nEvidencia da obra\n%%EOF".getBytes(java.nio.charset.StandardCharsets.US_ASCII);
        var upload = new org.springframework.mock.web.MockMultipartFile("arquivo", "planta.pdf", "application/pdf", pdf);

        var uploaded = mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                .multipart("/api/v1/workspace/medicoes/" + measurement.getId() + "/anexos").file(upload)
                .header("Authorization", token(admin)))
            .andExpect(status().isCreated()).andExpect(jsonPath("$.nomeArquivo").value("planta.pdf"))
            .andExpect(jsonPath("$.mime").value("application/pdf")).andExpect(jsonPath("$.tamanho").value(pdf.length))
            .andReturn();
        Long attachmentId = json.readTree(uploaded.getResponse().getContentAsString()).get("id").asLong();

        mvc.perform(get("/api/v1/workspace/medicoes/" + measurement.getId() + "/anexos/" + attachmentId + "/arquivo")
                .header("Authorization", token(admin)))
            .andExpect(status().isOk()).andExpect(content().contentType("application/pdf"))
            .andExpect(header().string("Content-Disposition", containsString("planta.pdf")))
            .andExpect(content().bytes(pdf));
        var spoofed = new org.springframework.mock.web.MockMultipartFile("arquivo", "falso.png", "image/png", pdf);
        mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                .multipart("/api/v1/workspace/medicoes/" + measurement.getId() + "/anexos").file(spoofed)
                .header("Authorization", token(admin)))
            .andExpect(status().isBadRequest());
        for (int index = 1; index < 20; index++) {
            mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                    .multipart("/api/v1/workspace/medicoes/" + measurement.getId() + "/anexos").file(upload)
                    .header("Authorization", token(admin)))
                .andExpect(status().isCreated());
        }
        mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                .multipart("/api/v1/workspace/medicoes/" + measurement.getId() + "/anexos").file(upload)
                .header("Authorization", token(admin)))
            .andExpect(status().isConflict());

        var auditor = user(admin.getEmpresaId(), "measurement-auditor@test.invalid", "AUDITOR");
        mvc.perform(get("/api/v1/workspace/medicoes/" + measurement.getId() + "/anexos/" + attachmentId + "/arquivo")
                .header("Authorization", token(auditor)))
            .andExpect(status().isOk()).andExpect(content().bytes(pdf));
        mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                .multipart("/api/v1/workspace/medicoes/" + measurement.getId() + "/anexos").file(upload)
                .header("Authorization", token(auditor)))
            .andExpect(status().isForbidden());

        em.find(MedicaoFisicaAnexoEntity.class, attachmentId).setSha256("0".repeat(64)); em.flush();
        mvc.perform(get("/api/v1/workspace/medicoes/" + measurement.getId() + "/anexos/" + attachmentId + "/arquivo")
                .header("Authorization", token(admin)))
            .andExpect(status().isConflict());

        Long foreignProject = em.createQuery("select p.id from ProjetoObraEntity p where p.empresaId=:t", Long.class)
            .setParameter("t", outsider.getEmpresaId()).getSingleResult();
        var foreignStage = EtapaCronogramaEntity.builder().projetoObraId(foreignProject).nomeEtapa("Pintura")
            .ordemExecucao(1).dataInicioPrevista(LocalDate.now()).dataFimPrevista(LocalDate.now().plusDays(5)).build();
        em.persist(foreignStage); em.flush();
        var foreignMeasurement = measurement(outsider.getEmpresaId(), foreignProject, foreignStage.getId(), outsider.getId(), "Pintura");
        em.persist(foreignMeasurement); em.flush();
        mvc.perform(get("/api/v1/workspace/medicoes/" + foreignMeasurement.getId() + "/anexos/" + attachmentId + "/arquivo")
                .header("Authorization", token(admin)))
            .andExpect(status().isNotFound());
    }

    private MedicaoFisicaEntity measurement(Long empresaId, Long projectId, Long stageId, Long authorId, String description) {
        return MedicaoFisicaEntity.builder().empresaId(empresaId).projetoObraId(projectId).etapaCronogramaId(stageId)
            .competencia(LocalDate.now()).descricao(description).quantidade(new BigDecimal("1.0000")).unidade("un")
            .percentualAnterior(BigDecimal.ZERO).percentualMedido(BigDecimal.ZERO).valorMedido(BigDecimal.ZERO)
            .status("EM_MEDICAO").criadoPor(authorId).build();
    }

    @Test void projectConfigurationSummaryPreservesSectionsAndRoleVisibility() throws Exception {
        Long projectId = ownProject();
        var stage = EtapaCronogramaEntity.builder().projetoObraId(projectId).nomeEtapa("Etapa resumida")
            .ordemExecucao(1).dataInicioPrevista(LocalDate.now()).dataFimPrevista(LocalDate.now().plusDays(2))
            .percentualExecutado(new BigDecimal("25.00")).build();
        em.persist(stage);
        em.persist(new MaterialPlanejadoObraEntity(projectId, "Cimento de teste", new BigDecimal("3.000"), "sacos"));
        em.persist(EquipeTrabalhoEntity.builder().projetoObraId(projectId).liderEncarregadoId(engineer.getId())
            .nomeEquipe("Equipe resumida").especialidade("ALVENARIA").quantidadeOperarios(2).build());
        em.flush();
        Long foreignProjectId = em.createQuery("select p.id from ProjetoObraEntity p where p.empresaId=:tenant", Long.class)
            .setParameter("tenant", outsider.getEmpresaId()).setMaxResults(1).getSingleResult();

        mvc.perform(get("/api/v1/workspace/projetos/" + projectId + "/configuracao")
                .header("Authorization", token(admin)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.projetoObraId").value(projectId))
            .andExpect(jsonPath("$.etapas.length()").value(6))
            .andExpect(jsonPath("$.cronograma").isArray())
            .andExpect(jsonPath("$.cronograma[0].nomeEtapa").value("Etapa resumida"))
            .andExpect(jsonPath("$.materiais").isArray())
            .andExpect(jsonPath("$.materiais[0].nome").value("Cimento de teste"))
            .andExpect(jsonPath("$.equipes").isArray())
            .andExpect(jsonPath("$.equipes[0].nomeEquipe").value("Equipe resumida"))
            .andExpect(jsonPath("$.modelos").isArray())
            .andExpect(jsonPath("$.clientes").isArray());

        mvc.perform(get("/api/v1/workspace/projetos/" + projectId + "/configuracao")
                .header("Authorization", token(engineer)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.modelos").isArray())
            .andExpect(jsonPath("$.clientes").doesNotExist());

        mvc.perform(get("/api/v1/workspace/projetos/" + foreignProjectId + "/configuracao")
                .header("Authorization", token(admin)))
            .andExpect(status().isNotFound());
        var collaborator = user(admin.getEmpresaId(), "configuration-summary-collaborator@test.invalid", "COLABORADOR");
        mvc.perform(get("/api/v1/workspace/projetos/" + projectId + "/configuracao")
                .header("Authorization", token(collaborator)))
            .andExpect(status().isForbidden());
    }

    @Test void waivingProjectSetupStepPersistsReasonAndAuditWithoutDuplicates() throws Exception {
        Long projectId = ownProject();
        String path = "/api/v1/workspace/projetos/" + projectId + "/configuracao/materiais/dispensa";
        var waiver = Map.of("justificativa", "Materiais serão contratados pelo cliente.");
        mvc.perform(put(path).header("Authorization", token(admin)).contentType("application/json")
                .content(json.writeValueAsString(waiver)))
            .andExpect(status().isOk()).andExpect(jsonPath("$.etapa").value("materiais"))
            .andExpect(jsonPath("$.status").value("NAO_SE_APLICA"));
        mvc.perform(put(path).header("Authorization", token(admin)).contentType("application/json")
                .content(json.writeValueAsString(Map.of("justificativa", "A compra será centralizada."))))
            .andExpect(status().isOk());
        em.flush();
        em.clear();
        var saved = em.createQuery("select e from ProjetoConfiguracaoEtapaEntity e where e.empresaId=:tenant " +
                        "and e.projetoObraId=:project and e.etapa='materiais'", ProjetoConfiguracaoEtapaEntity.class)
            .setParameter("tenant", admin.getEmpresaId()).setParameter("project", projectId).getSingleResult();
        Assertions.assertEquals("A compra será centralizada.", saved.getJustificativa());
        Assertions.assertEquals(admin.getId(), saved.getUsuarioId());
        Assertions.assertEquals(2L, em.createQuery("select count(l) from LogAuditoriaEntity l " +
                        "where l.acao='DISPENSAR_ETAPA_CONFIGURACAO' and l.entidadeId=:project", Long.class)
            .setParameter("project", projectId).getSingleResult());

        mvc.perform(put("/api/v1/workspace/projetos/" + projectId + "/configuracao/cronograma/dispensa")
                .header("Authorization", token(admin)).contentType("application/json")
                .content(json.writeValueAsString(waiver)))
            .andExpect(status().isBadRequest());
        var collaborator = user(admin.getEmpresaId(), "waiver-collaborator@test.invalid", "COLABORADOR");
        mvc.perform(put(path).header("Authorization", token(collaborator)).contentType("application/json")
                .content(json.writeValueAsString(waiver)))
            .andExpect(status().isForbidden());
        Long foreignProject = em.createQuery("select p.id from ProjetoObraEntity p where p.empresaId=:tenant", Long.class)
            .setParameter("tenant", outsider.getEmpresaId()).setMaxResults(1).getSingleResult();
        mvc.perform(put("/api/v1/workspace/projetos/" + foreignProject + "/configuracao/materiais/dispensa")
                .header("Authorization", token(admin)).contentType("application/json")
                .content(json.writeValueAsString(waiver)))
            .andExpect(status().isNotFound());
    }

    @Test void copiesOnlyActiveTeamFromSameCompanyAndRejectsDuplicateName() throws Exception {
        Long targetProject = ownProject();
        project(admin.getEmpresaId(), engineer.getId(), "Obra de origem para cópia");
        Long sourceProject = em.createQuery("select p.id from ProjetoObraEntity p where p.empresaId=:company " +
                "and p.nome='Obra de origem para cópia'", Long.class)
            .setParameter("company", admin.getEmpresaId()).getSingleResult();
        Long sourceTeam = create("/equipes", Map.of("projetoObraId", sourceProject,
            "liderEncarregadoId", engineer.getId(), "nomeEquipe", "Equipe para copiar",
            "especialidade", "ALVENARIA", "quantidadeOperarios", 4)).get("id").asLong();

        Long foreignProject = em.createQuery("select p.id from ProjetoObraEntity p where p.empresaId=:company order by p.id", Long.class)
            .setParameter("company", outsider.getEmpresaId()).setMaxResults(1).getSingleResult();
        String foreignTeamJson = mvc.perform(post("/api/v1/workspace/equipes").header("Authorization", token(outsider))
                .contentType("application/json").content(json.writeValueAsString(Map.of("projetoObraId", foreignProject,
                    "liderEncarregadoId", outsider.getId(), "nomeEquipe", "Equipe de outra empresa",
                    "especialidade", "PINTURA", "quantidadeOperarios", 2))))
            .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        Long foreignTeam = json.readTree(foreignTeamJson).get("id").asLong();

        mvc.perform(post("/api/v1/workspace/projetos/" + targetProject + "/configuracao/equipes/" + foreignTeam)
                .header("Authorization", token(admin)))
            .andExpect(status().isNotFound());
        mvc.perform(post("/api/v1/workspace/projetos/" + targetProject + "/configuracao/equipes/" + sourceTeam)
                .header("Authorization", token(admin)))
            .andExpect(status().isNoContent());
        mvc.perform(post("/api/v1/workspace/projetos/" + targetProject + "/configuracao/equipes/" + sourceTeam)
                .header("Authorization", token(admin)))
            .andExpect(status().isConflict());
        em.flush();
        em.clear();
        Assertions.assertEquals(1L, em.createQuery("select count(e) from EquipeTrabalhoEntity e " +
                "where e.projetoObraId=:project and e.nomeEquipe='Equipe para copiar'", Long.class)
            .setParameter("project", targetProject).getSingleResult());
    }

    @Test void editingClientUnitKeepsProjectScopeAndRejectsDuplicateAssignment() throws Exception {
        Long projectId = ownProject();
        Long firstUnit = create("/unidades", Map.of("projetoObraId", projectId, "codigoUnidade", "A-101",
            "areaPrivativaM2", 60, "valorTabela", 250000)).get("id").asLong();
        Long secondUnit = create("/unidades", Map.of("projetoObraId", projectId, "codigoUnidade", "A-102",
            "areaPrivativaM2", 65, "valorTabela", 270000)).get("id").asLong();
        var firstClient = user(admin.getEmpresaId(), "client-unit-first@test.invalid", "CLIENTE");
        Long firstAccess = create("/acessos", Map.of("usuarioId", firstClient.getId(), "projetoObraId", projectId,
            "unidadeImobiliariaId", firstUnit)).get("id").asLong();
        create("/acessos", Map.of("usuarioId", firstClient.getId(), "projetoObraId", projectId,
            "unidadeImobiliariaId", secondUnit));

        mvc.perform(put("/api/v1/workspace/projetos/" + projectId + "/configuracao/clientes/" + firstAccess)
                .header("Authorization", token(admin)).contentType("application/json")
                .content(json.writeValueAsString(Map.of("unidadeImobiliariaId", secondUnit))))
            .andExpect(status().isConflict());
        project(admin.getEmpresaId(), engineer.getId(), "Unidade de outro projeto");
        Long otherUnit = create("/unidades", Map.of("projetoObraId", em.createQuery(
                "select p.id from ProjetoObraEntity p where p.empresaId=:company and p.nome='Unidade de outro projeto'", Long.class)
            .setParameter("company", admin.getEmpresaId()).getSingleResult(), "codigoUnidade", "B-201",
            "areaPrivativaM2", 55, "valorTabela", 230000)).get("id").asLong();

        mvc.perform(put("/api/v1/workspace/projetos/" + projectId + "/configuracao/clientes/" + firstAccess)
                .header("Authorization", token(admin)).contentType("application/json")
                .content(json.writeValueAsString(Map.of("unidadeImobiliariaId", otherUnit))))
            .andExpect(status().isBadRequest());
        em.flush();
        em.clear();
        Assertions.assertEquals(firstUnit, em.find(AcessoExternoEntity.class, firstAccess).getUnidadeImobiliariaId());
    }

    @Test void assigningEmployeesToProjectPersistsTeamHistoryAndBlocksCrossProjectTransfer() throws Exception {
        Long projectId = ownProject();
        Long departmentId = rh("estrutura", Map.of("tipo", "DEPARTAMENTO", "nome", "Departamento atribuição", "ativo", true))
            .get("id").asLong();
        Long jobId = rh("estrutura", Map.of("tipo", "CARGO", "nome", "Cargo atribuição", "departamentoId", departmentId, "ativo", true))
            .get("id").asLong();
        Long teamId = create("/equipes", Map.of("projetoObraId", projectId, "liderEncarregadoId", engineer.getId(),
            "nomeEquipe", "Equipe de atribuição", "especialidade", "ALVENARIA", "quantidadeOperarios", 3))
            .get("id").asLong();
        var employee = new RhFuncionarioEntity();
        employee.setEmpresaId(admin.getEmpresaId());
        employee.setMatricula("RH-ATRIB-01");
        employee.setNome("Funcionário para atribuição");
        employee.setCpf("12345678901");
        employee.setAdmissao(LocalDate.now().minusDays(10));
        employee.setVinculo("CLT");
        employee.setSituacao("ATIVO");
        employee.setDepartamentoId(departmentId);
        employee.setCargoId(jobId);
        employee.setSalarioBase(new BigDecimal("4500.00"));
        employee.setJornadaSemanalMinutos(2400);
        em.persist(employee);
        em.flush();

        String request = json.writeValueAsString(Map.of("equipeId", teamId, "motivo", "Atribuição à frente de obra",
            "funcionarios", List.of(Map.of("funcionarioId", employee.getId()))));
        mvc.perform(put("/api/v1/workspace/projetos/" + projectId + "/responsaveis")
                .header("Authorization", token(admin)).contentType("application/json").content(request))
            .andExpect(status().isOk()).andExpect(jsonPath("$.vinculados").value(1));
        em.flush();
        em.clear();
        var assigned = em.find(RhFuncionarioEntity.class, employee.getId());
        Assertions.assertEquals(projectId, assigned.getProjetoObraId());
        Assertions.assertEquals(teamId, assigned.getEquipeId());
        Assertions.assertTrue(em.createQuery("select count(h) from RhHistoricoEntity h where h.funcionarioId=:employee", Long.class)
            .setParameter("employee", employee.getId()).getSingleResult() >= 1);
        Assertions.assertEquals(1L, em.createQuery("select count(l) from LogAuditoriaEntity l where l.acao='VINCULAR_RESPONSAVEIS_OBRA' and l.entidadeId=:project", Long.class)
            .setParameter("project", projectId).getSingleResult());

        project(admin.getEmpresaId(), engineer.getId(), "Projeto de destino alternativo");
        Long otherProject = em.createQuery("select p.id from ProjetoObraEntity p where p.empresaId=:company " +
                "and p.nome='Projeto de destino alternativo'", Long.class)
            .setParameter("company", admin.getEmpresaId()).getSingleResult();
        mvc.perform(put("/api/v1/workspace/projetos/" + otherProject + "/responsaveis")
                .header("Authorization", token(admin)).contentType("application/json")
                .content(json.writeValueAsString(Map.of("motivo", "Transferência não autorizada",
                    "funcionarios", List.of(Map.of("funcionarioId", employee.getId()))))))
            .andExpect(status().isConflict());
    }

    @Test void storesVersionedAcceptanceAndAllowsSeparateMarketingRevocation() throws Exception {
        String path="/api/v1/privacidade/preferencias";
        mvc.perform(get(path).header("Authorization",token(admin)))
            .andExpect(status().isOk()).andExpect(jsonPath("$.aceitou").value(false));
        String version="2026-12-06";
        mvc.perform(post(path).header("Authorization",token(admin)).contentType("application/json")
            .content(json.writeValueAsString(Map.of("versao",version,"aceitou",false,"marketing",true))))
            .andExpect(status().isBadRequest());
        mvc.perform(post(path).header("Authorization",token(admin)).contentType("application/json")
            .content(json.writeValueAsString(Map.of("versao",version,"aceitou",true,"marketing",true))))
            .andExpect(status().isOk()).andExpect(jsonPath("$.marketing").value(true));
        mvc.perform(post(path).header("Authorization",token(admin)).contentType("application/json")
            .content(json.writeValueAsString(Map.of("versao",version,"aceitou",false,"marketing",false))))
            .andExpect(status().isOk()).andExpect(jsonPath("$.aceitou").value(true));
        em.flush();
        em.clear();
        mvc.perform(get(path).header("Authorization",token(admin)))
            .andExpect(status().isOk()).andExpect(jsonPath("$.aceitou").value(true))
            .andExpect(jsonPath("$.marketing").value(false));
    }

    @Test void projectDeletionRequiresPermissionTenantAndExactConfirmation() throws Exception {
        Long id=ownProject();
        String path="/api/v1/workspace/projetos/"+id;
        String confirmation=json.writeValueAsString(Map.of("confirmacao","Obra da empresa A"));
        var foreignAdmin=user(outsider.getEmpresaId(),"foreign-admin@test.invalid","SUPER_ADMIN");
        mvc.perform(post(path+"/arquivar").header("Authorization",token(engineer)).contentType("application/json").content(confirmation))
            .andExpect(status().isForbidden());
        mvc.perform(post(path+"/arquivar").header("Authorization",token(foreignAdmin)).contentType("application/json").content(confirmation))
            .andExpect(status().isNotFound());
        mvc.perform(post(path+"/arquivar").header("Authorization",token(admin)).contentType("application/json")
                .content(json.writeValueAsString(Map.of("confirmacao","Nome incorreto"))))
            .andExpect(status().isConflict());
        mvc.perform(post(path+"/arquivar").header("Authorization",token(admin)).contentType("application/json").content(confirmation))
            .andExpect(status().isNoContent());
        em.flush();
        em.clear();
        Assertions.assertTrue(em.find(ProjetoObraEntity.class,id).isArquivado());
        mvc.perform(get("/api/v1/workspace/registros/projetos").header("Authorization", token(admin)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.items[?(@.id==" + id + ")]").isEmpty());
        mvc.perform(get("/api/v1/workspace/arquivados/projetos").header("Authorization", token(admin)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.items[?(@.id==" + id + ")]").isNotEmpty());
        String archivePath="/api/v1/workspace/arquivados/projetos/"+id;
        String purgeBody=json.writeValueAsString(Map.of("nome","Obra da empresa A"));
        mvc.perform(post(archivePath+"/restaurar").header("Authorization",token(foreignAdmin)))
            .andExpect(status().isNotFound());
        mvc.perform(post(archivePath+"/restaurar").header("Authorization",token(admin)))
            .andExpect(status().isNoContent());
        mvc.perform(get("/api/v1/workspace/registros/projetos").header("Authorization",token(admin)))
            .andExpect(jsonPath("$.items[?(@.id==" + id + ")]").isNotEmpty());
        mvc.perform(delete(archivePath).header("Authorization",token(admin)).contentType("application/json").content(purgeBody))
            .andExpect(status().isNotFound());
        mvc.perform(post(path+"/arquivar").header("Authorization",token(admin)).contentType("application/json").content(confirmation))
            .andExpect(status().isNoContent());
        mvc.perform(delete(archivePath).header("Authorization",token(admin)).contentType("application/json").content(purgeBody))
            .andExpect(status().isNoContent());
        em.clear();
        Assertions.assertNull(em.find(ProjetoObraEntity.class,id));

        Assertions.assertEquals(2L,em.createQuery("select count(l) from LogAuditoriaEntity l where l.acao='ARQUIVAR_PROJETO' and l.entidadeId=:id",Long.class)
            .setParameter("id",id).getSingleResult());
    }

    @Test void unusedSupplierAndTeamCanBeDeletedByTheirAllowedRoles() throws Exception {
        Long supplier=create("/fornecedores",Map.of("cnpj","12345678000190","razaoSocial","Fornecedor vazio","categoriaFornecimento","INSUMOS")).get("id").asLong();
        var finance=user(admin.getEmpresaId(),"deletion-finance@test.invalid","FINANCEIRO");
        mvc.perform(post("/api/v1/workspace/fornecedores/"+supplier+"/arquivar").header("Authorization",token(engineer)).contentType("application/json").content("{\"confirmacao\":\"Fornecedor vazio\"}")).andExpect(status().isForbidden());
        mvc.perform(post("/api/v1/workspace/fornecedores/"+supplier+"/arquivar").header("Authorization",token(finance)).contentType("application/json").content("{\"confirmacao\":\"Fornecedor vazio\"}")).andExpect(status().isNoContent());
        Long team=create("/equipes",Map.of("projetoObraId",ownProject(),"liderEncarregadoId",engineer.getId(),"nomeEquipe","Equipe vazia","especialidade","ALVENARIA","quantidadeOperarios",1)).get("id").asLong();
        mvc.perform(post("/api/v1/workspace/equipes/"+team+"/arquivar").header("Authorization",token(finance)).contentType("application/json").content("{\"confirmacao\":\"Equipe vazia\"}")).andExpect(status().isForbidden());
        mvc.perform(post("/api/v1/workspace/equipes/"+team+"/arquivar").header("Authorization",token(engineer)).contentType("application/json").content("{\"confirmacao\":\"Equipe vazia\"}")).andExpect(status().isNoContent());
        org.junit.jupiter.api.Assertions.assertTrue(em.find(FornecedorB2BEntity.class,supplier).isArquivado());
        org.junit.jupiter.api.Assertions.assertTrue(em.find(EquipeTrabalhoEntity.class,team).isArquivado());
    }
    @Test void deletionPreservesLinkedOperationalRecords() throws Exception {
        var flow=workflow();Long supplier=em.find(ContratoServicoEntity.class,flow.get("contract")).getFornecedorB2bId();
        for(var entry:Map.of("projetos/"+flow.get("project"),"Obra da empresa A","equipes/"+flow.get("team"),"Equipe de teste","fornecedores/"+supplier,"Fornecedor de teste").entrySet())
            mvc.perform(post("/api/v1/workspace/"+entry.getKey()+"/arquivar").header("Authorization",token(admin)).contentType("application/json").content(json.writeValueAsString(Map.of("confirmacao",entry.getValue())))).andExpect(status().isNoContent());
        org.junit.jupiter.api.Assertions.assertNotNull(em.find(SolicitacaoServicoEntity.class,flow.get("order")));
        org.junit.jupiter.api.Assertions.assertNotNull(em.find(ContratoServicoEntity.class,flow.get("contract")));
    }
    @Test void deletionPreservesLegacyBimInsteadOfCascading() throws Exception {
        Long id=ownProject();
        em.createNativeQuery("insert into elemento_bim_3d(projeto_obra_id,categoria_ifc,nome_identificador) values(:id,'IfcWall','Parede legada')").setParameter("id",id).executeUpdate();
        mvc.perform(post("/api/v1/workspace/projetos/"+id+"/arquivar").header("Authorization",token(admin)).contentType("application/json").content("{\"confirmacao\":\"Obra da empresa A\"}")).andExpect(status().isNoContent());
        org.junit.jupiter.api.Assertions.assertEquals(1L,((Number)em.createNativeQuery("select count(*) from elemento_bim_3d where projeto_obra_id=:id").setParameter("id",id).getSingleResult()).longValue());
    }
    @Test void projectApiRejectsPastDatesAndPreservesExistingHistoryOnEdit() throws Exception {
        Long originalProject=ownProject();
        var body=new java.util.HashMap<String,Object>(Map.of("nome","Planejamento válido","engenheiroResponsavelId",engineer.getId(),"vgvEstimado",100,"areaTotalM2",50,"dataInicio",LocalDate.now(),"dataPrevisaoFim",LocalDate.now().minusDays(1)));
        mvc.perform(post("/api/v1/workspace/projetos").header("Authorization",token(admin)).contentType("application/json").content(json.writeValueAsString(body))).andExpect(status().isBadRequest());
        body.put("dataInicio",LocalDate.now().minusDays(2));body.put("dataPrevisaoFim",LocalDate.now().minusDays(1));
        mvc.perform(post("/api/v1/workspace/projetos").header("Authorization",token(admin)).contentType("application/json").content(json.writeValueAsString(body))).andExpect(status().isBadRequest());
        body.put("dataInicio",LocalDate.now());body.put("dataPrevisaoFim",LocalDate.now());create("/projetos",body);
        var old=em.find(ProjetoObraEntity.class,originalProject);old.setDataInicio(LocalDate.now().minusDays(20));old.setDataPrevisaoFim(LocalDate.now().minusDays(10));em.flush();
        body.put("dataInicio",old.getDataInicio());body.put("dataPrevisaoFim",old.getDataPrevisaoFim());
        mvc.perform(put("/api/v1/workspace/projetos/"+old.getId()).header("Authorization",token(admin)).contentType("application/json").content(json.writeValueAsString(body))).andExpect(status().isOk());
        body.put("dataPrevisaoFim",LocalDate.now().plusDays(5));
        mvc.perform(put("/api/v1/workspace/projetos/"+old.getId()).header("Authorization",token(admin)).contentType("application/json").content(json.writeValueAsString(body))).andExpect(status().isOk());
        body.put("dataInicio",LocalDate.now().minusDays(19));
        mvc.perform(put("/api/v1/workspace/projetos/"+old.getId()).header("Authorization",token(admin)).contentType("application/json").content(json.writeValueAsString(body))).andExpect(status().isBadRequest());
    }
    @Test void planningEndpointsRejectPastContractsStagesAndCoverage() throws Exception {
        var ids=workflow();var contract=em.find(ContratoServicoEntity.class,ids.get("contract"));
        mvc.perform(post("/api/v1/workspace/contratos").header("Authorization",token(admin)).contentType("application/json").content(json.writeValueAsString(Map.of("projetoObraId",ids.get("project"),"fornecedorB2bId",contract.getFornecedorB2bId(),"numeroContrato","CT-PAST","valorTotal",100,"retencaoTecnicaPct",0,"tempoLimiteSlaHoras",48,"dataInicio",LocalDate.now().minusDays(2),"dataTermino",LocalDate.now().minusDays(1))))).andExpect(status().isBadRequest());
        mvc.perform(post("/api/v1/workspace/cronograma").header("Authorization",token(admin)).contentType("application/json").content(json.writeValueAsString(Map.of("projetoObraId",ids.get("project"),"nomeEtapa","Etapa passada","ordemExecucao",1,"dataInicioPrevista",LocalDate.now().minusDays(2),"dataFimPrevista",LocalDate.now().minusDays(1))))).andExpect(status().isBadRequest());
        var fixture=warrantyFixture(ids.get("project"));
        mvc.perform(post("/api/v1/workspace/coberturas").header("Authorization",token(admin)).contentType("application/json").content(json.writeValueAsString(Map.of("unidadeId",fixture.get("unit"),"categoria","TESTE","dataInicio",LocalDate.now().minusDays(2),"dataFim",LocalDate.now().minusDays(1),"descricao","Cobertura passada","ativo",true)))).andExpect(status().isBadRequest());
    }
    @Test void plannedHolidaysCannotBeBackdatedButMedicalHistoryCanBeRecorded() throws Exception {
        Long employee=hrEmployee();var body=new java.util.HashMap<String,Object>(Map.of("funcionarioId",employee,"tipo","FERIAS","inicio",LocalDate.now().minusDays(2),"fim",LocalDate.now().minusDays(1)));
        mvc.perform(post("/api/v1/workspace/rh/afastamentos").header("Authorization",token(admin)).contentType("application/json").content(json.writeValueAsString(body))).andExpect(status().isBadRequest());
        body.put("tipo","ATESTADO");rh("afastamentos",body);
    }

    @Test void contextualOptionsOnlyReturnRecordsFromTheSelectedProject() throws Exception {
        var flow=workflow();
        var second=ProjetoObraEntity.builder().empresaId(admin.getEmpresaId()).engenheiroResponsavelId(engineer.getId()).nome("Segunda obra")
            .vgvEstimado(BigDecimal.TEN).areaTotalM2(BigDecimal.TEN).dataInicio(LocalDate.now()).dataPrevisaoFim(LocalDate.now().plusDays(10)).build();em.persist(second);em.flush();
        create("/equipes",Map.of("projetoObraId",second.getId(),"liderEncarregadoId",engineer.getId(),"nomeEquipe","Outra equipe","especialidade","ALVENARIA","quantidadeOperarios",2));
        create("/estoque",Map.of("projetoObraId",second.getId(),"sku","SECOND","nome","Outro material","categoria","Insumos","unidadeMedida","kg","estoqueMinimo",1,"custoUnitarioMedio",1));
        create("/unidades",Map.of("projetoObraId",second.getId(),"codigoUnidade","B-1","areaPrivativaM2",50,"valorTabela",100));
        mvc.perform(get("/api/v1/workspace/opcoes/equipes").param("contratoServicoId",flow.get("contract").toString()).header("Authorization",token(admin)))
            .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(1)).andExpect(jsonPath("$[0].id").value(flow.get("team")))
            .andExpect(jsonPath("$[0].projetoObraId").value(flow.get("project"))).andExpect(jsonPath("$[0].empreendimento").value("Obra da empresa A"));
        mvc.perform(get("/api/v1/workspace/opcoes/estoque").param("ordemServicoId",flow.get("order").toString()).header("Authorization",token(admin)))
            .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(1)).andExpect(jsonPath("$[0].id").value(flow.get("item")));
        mvc.perform(get("/api/v1/workspace/opcoes/unidades").param("projetoObraId",flow.get("project").toString()).header("Authorization",token(admin)))
            .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(0));
        mvc.perform(get("/api/v1/workspace/opcoes/ordens").header("Authorization",token(admin)))
            .andExpect(status().isOk()).andExpect(jsonPath("$[0].empreendimento").value("Obra da empresa A"));
        mvc.perform(get("/api/v1/workspace/opcoes/equipes").param("contratoServicoId",flow.get("contract").toString()).header("Authorization",token(outsider)))
            .andExpect(status().isNotFound());
        mvc.perform(get("/api/v1/workspace/opcoes/estoque").param("ordemServicoId",flow.get("order").toString()).header("Authorization",token(outsider)))
            .andExpect(status().isNotFound());
        mvc.perform(get("/api/v1/workspace/opcoes/unidades").param("projetoObraId",second.getId().toString()).header("Authorization",token(outsider)))
            .andExpect(status().isNotFound());
        mvc.perform(get("/api/v1/workspace/opcoes/equipes").param("contratoServicoId",flow.get("contract").toString()).param("projetoObraId",second.getId().toString()).header("Authorization",token(admin)))
            .andExpect(status().isBadRequest());
    }

    @Test void hrJobOptionsFollowTheDepartmentAndRejectOtherCompanyFilters() throws Exception {
        Long first=rh("estrutura",Map.of("tipo","DEPARTAMENTO","nome","Departamento A","ativo",true)).get("id").asLong();
        Long second=rh("estrutura",Map.of("tipo","DEPARTAMENTO","nome","Departamento B","ativo",true)).get("id").asLong();
        Long job=rh("estrutura",Map.of("tipo","CARGO","nome","Cargo A","departamentoId",first,"ativo",true)).get("id").asLong();
        rh("estrutura",Map.of("tipo","CARGO","nome","Cargo B","departamentoId",second,"ativo",true));
        mvc.perform(get("/api/v1/workspace/rh/opcoes/cargos").param("departamentoId",first.toString()).header("Authorization",token(admin)))
            .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(1)).andExpect(jsonPath("$[0].id").value(job));
        var foreign=user(outsider.getEmpresaId(),"foreignhr-filter@test.invalid","RH");
        mvc.perform(get("/api/v1/workspace/rh/opcoes/cargos").param("departamentoId",first.toString()).header("Authorization",token(foreign)))
            .andExpect(status().isNotFound());
        var flow=workflow();
        mvc.perform(get("/api/v1/workspace/rh/opcoes/equipes").param("projetoObraId",flow.get("project").toString()).header("Authorization",token(admin)))
            .andExpect(status().isOk()).andExpect(jsonPath("$[0].id").value(flow.get("team")));
        mvc.perform(get("/api/v1/workspace/rh/opcoes/equipes").param("projetoObraId",flow.get("project").toString()).header("Authorization",token(foreign)))
            .andExpect(status().isNotFound());
    }

    private org.springframework.mock.web.MockMultipartFile photoFixture() throws Exception {
        var image=new java.awt.image.BufferedImage(2,2,java.awt.image.BufferedImage.TYPE_INT_RGB);
        var bytes=new java.io.ByteArrayOutputStream();javax.imageio.ImageIO.write(image,"png",bytes);image.flush();
        return new org.springframework.mock.web.MockMultipartFile("arquivo","foto.png","image/png",bytes.toByteArray());
    }
    @Test void severeQualityRequiresPhotoAndPrivateEvidenceVerifiesHash() throws Exception {
        var body=Map.of("projetoObraId",ownProject(),"responsavelId",engineer.getId(),"titulo","Ocorrência grave","normaRegulamentadora","Referência","grauSeveridade","ALTA");
        mvc.perform(post("/api/v1/workspace/qualidade").header("Authorization",token(admin)).contentType("application/json").content(json.writeValueAsString(body))).andExpect(status().isBadRequest());
        var metadata=new org.springframework.mock.web.MockMultipartFile("dados","dados.json","application/json",json.writeValueAsBytes(body));
        var result=mvc.perform(multipart("/api/v1/workspace/qualidade").file(metadata).file(photoFixture()).header("Authorization",token(admin))).andExpect(status().isCreated()).andReturn();
        Long id=json.readTree(result.getResponse().getContentAsString()).get("id").asLong();
        var list=mvc.perform(get("/api/v1/workspace/qualidade/"+id+"/evidencias").header("Authorization",token(engineer))).andExpect(status().isOk())
            .andExpect(jsonPath("$[0].arquivoKey").doesNotExist()).andExpect(jsonPath("$.length()").value(1)).andReturn();
        Long fileId=json.readTree(list.getResponse().getContentAsString()).get(0).get("id").asLong();
        String path="/api/v1/workspace/qualidade/"+id+"/evidencias/"+fileId+"/arquivo";
        mvc.perform(get(path).header("Authorization",token(engineer))).andExpect(status().isOk()).andExpect(content().contentType("image/png"));
        mvc.perform(get(path).header("Authorization",token(outsider))).andExpect(status().isNotFound());
        var staff=user(admin.getEmpresaId(),"evidence-staff@test.invalid","COLABORADOR");
        mvc.perform(get(path).header("Authorization",token(staff))).andExpect(status().isForbidden());
        var evidence=em.find(EvidenciaQualidadeEntity.class,fileId);String original=evidence.getArquivoKey(),tampered=documentStorage.put("alterado".getBytes(java.nio.charset.StandardCharsets.UTF_8));
        try {evidence.setArquivoKey(tampered);em.flush();mvc.perform(get(path).header("Authorization",token(admin))).andExpect(status().isConflict());}
        finally {evidence.setArquivoKey(original);documentStorage.delete(tampered);}
        mvc.perform(patch("/api/v1/workspace/qualidade/"+id+"/status").header("Authorization",token(admin)).contentType("application/json").content("{\"status\":\"RESOLVIDO\"}")).andExpect(status().isOk());
        mvc.perform(multipart("/api/v1/workspace/qualidade/"+id+"/evidencias").file(photoFixture()).header("Authorization",token(admin))).andExpect(status().isConflict());
    }
    @Test void qualityRejectsForgedImageContentAndLegacySevereClosureWithoutEvidence() throws Exception {
        var metadata=new org.springframework.mock.web.MockMultipartFile("dados","dados.json","application/json",json.writeValueAsBytes(Map.of("projetoObraId",ownProject(),"responsavelId",engineer.getId(),"titulo","Foto maliciosa","normaRegulamentadora","Referência","grauSeveridade","CRITICA")));
        var fake=new org.springframework.mock.web.MockMultipartFile("arquivo","foto.png","image/png","<svg onload='alert(1)'/>".getBytes(java.nio.charset.StandardCharsets.UTF_8));
        mvc.perform(multipart("/api/v1/workspace/qualidade").file(metadata).file(fake).header("Authorization",token(admin))).andExpect(status().isBadRequest());
        var occurrence=OcorrenciaQualidadeEntity.builder().projetoObraId(ownProject()).responsavelId(engineer.getId()).titulo("Legado grave").normaRegulamentadora("Referência").grauSeveridade("ALTA").statusPlanoAcao("PENDENTE").build();em.persist(occurrence);
        mvc.perform(patch("/api/v1/workspace/qualidade/"+occurrence.getId()+"/status").header("Authorization",token(admin)).contentType("application/json").content("{\"status\":\"RESOLVIDO\"}")).andExpect(status().isConflict());
    }
    private Map<String,Long> warrantyFixture(Long project) throws Exception {
        Long unit=create("/unidades",Map.of("projetoObraId",project,"codigoUnidade","GAR-001","areaPrivativaM2",50,"valorTabela",1000)).get("id").asLong();
        var client=user(admin.getEmpresaId(),"warranty-client@test.invalid","CLIENTE");
        create("/acessos",Map.of("usuarioId",client.getId(),"projetoObraId",project,"unidadeImobiliariaId",unit));
        return Map.of("unit",unit,"client",client.getId());
    }
    @Test void warrantyClassifiesCoverageSchedulesInspectionAndConvertsExactlyOnce() throws Exception {
        var flow=workflow();var fixture=warrantyFixture(flow.get("project"));
        create("/coberturas",Map.of("unidadeId",fixture.get("unit"),"categoria","INFILTRACAO","dataInicio",LocalDate.now(),"dataFim",LocalDate.now().plusDays(30),"descricao","Condição administrativa cadastrada","ativo",true));
        Long id=create("/garantias",Map.of("unidadeImobiliariaId",fixture.get("unit"),"usuarioClienteId",fixture.get("client"),"descricaoDefeito","Infiltração na parede da unidade","categoriaDefeito","infiltracao")).get("id").asLong();
        org.junit.jupiter.api.Assertions.assertEquals("DENTRO_PRAZO",em.find(GarantiaPosVendaEntity.class,id).getSituacaoCobertura());
        String path="/api/v1/workspace/garantias/"+id;
        var order=Map.of("contratoServicoId",flow.get("contract"),"equipeTrabalhoId",flow.get("team"),"prioridade","MEDIA");
        mvc.perform(post(path+"/ordem").header("Authorization",token(admin)).contentType("application/json").content(json.writeValueAsString(order))).andExpect(status().isConflict());
        mvc.perform(post(path+"/avaliacao").header("Authorization",token(engineer)).contentType("application/json").content("{\"decisao\":\"COBERTA\",\"motivo\":\"Defeito confirmado na avaliação técnica\"}")).andExpect(status().isOk());
        mvc.perform(post(path+"/vistoria").header("Authorization",token(admin)).contentType("application/json").content(json.writeValueAsString(Map.of("responsavelId",engineer.getId(),"data",java.time.OffsetDateTime.now().plusDays(1))))).andExpect(status().isOk());
        for(int i=0;i<2;i++) mvc.perform(post(path+"/ordem").header("Authorization",token(admin)).contentType("application/json").content(json.writeValueAsString(order))).andExpect(status().isOk());
        Long linked=em.find(GarantiaPosVendaEntity.class,id).getOrdemServicoId();
        org.junit.jupiter.api.Assertions.assertEquals(2L,em.createQuery("select count(o) from SolicitacaoServicoEntity o where o.contratoServicoId=:c",Long.class).setParameter("c",flow.get("contract")).getSingleResult());
        mvc.perform(patch(path+"/status").header("Authorization",token(admin)).contentType("application/json").content("{\"status\":\"CONCLUIDO\"}")).andExpect(status().isConflict());
        for(String state:new String[]{"EM_ANDAMENTO","CONCLUIDO"}) mvc.perform(patch("/api/v1/workspace/ordens/"+linked+"/status").header("Authorization",token(admin)).contentType("application/json").content(json.writeValueAsString(Map.of("status",state)))).andExpect(status().isOk());
        mvc.perform(patch(path+"/status").header("Authorization",token(admin)).contentType("application/json").content("{\"status\":\"CONCLUIDO\"}")).andExpect(status().isOk());
        mvc.perform(post(path+"/vistoria").header("Authorization",token(outsider)).contentType("application/json").content(json.writeValueAsString(Map.of("responsavelId",outsider.getId(),"data",java.time.OffsetDateTime.now().plusDays(1))))).andExpect(status().isNotFound());
    }
    @Test void warrantyRejectsUnlinkedClientsAndNotificationsArePrivate() throws Exception {
        var fixture=warrantyFixture(ownProject());var client=em.find(UsuarioEntity.class,fixture.get("client"));
        long notificationsBefore=em.createQuery("select count(n) from NotificacaoEntity n where n.usuarioId=:user",Long.class)
            .setParameter("user",client.getId()).getSingleResult();
        mvc.perform(post("/api/v1/workspace/garantias").header("Authorization",token(admin)).contentType("application/json").content(json.writeValueAsString(Map.of("unidadeImobiliariaId",fixture.get("unit"),"usuarioClienteId",engineer.getId(),"descricaoDefeito","Descrição de teste","categoriaDefeito","Teste")))).andExpect(status().isBadRequest());
        Long id=create("/garantias",Map.of("unidadeImobiliariaId",fixture.get("unit"),"usuarioClienteId",client.getId(),"descricaoDefeito","Descrição de teste","categoriaDefeito","Teste")).get("id").asLong();
        mvc.perform(post("/api/v1/workspace/garantias/"+id+"/avaliacao").header("Authorization",token(engineer)).contentType("application/json").content("{\"decisao\":\"NAO_COBERTA\",\"motivo\":\"Avaliação negativa com justificativa registrada\"}")).andExpect(status().isOk());
        var notes=mvc.perform(get("/api/v1/workspace/notificacoes").header("Authorization",token(client))).andExpect(status().isOk()).andExpect(jsonPath("$.total").value(notificationsBefore+1)).andReturn();
        Long notification=json.readTree(notes.getResponse().getContentAsString()).get("items").get(0).get("id").asLong();
        mvc.perform(post("/api/v1/workspace/notificacoes/"+notification+"/ler").header("Authorization",token(engineer))).andExpect(status().isNotFound());
        mvc.perform(post("/api/v1/workspace/notificacoes/"+notification+"/ler").header("Authorization",token(client))).andExpect(status().isNoContent());
        mvc.perform(get("/api/v1/workspace/notificacoes").header("Authorization",token(outsider))).andExpect(jsonPath("$.total").value(0));
    }
    @Test void userRegistrationIgnoresIdentityFieldsAndRejectsOversizedNames() throws Exception {
        var body=new java.util.HashMap<String,Object>(Map.of("nome","Conta sem privilégios","email","mass-assignment@test.invalid","senhaHash","SenhaDeTeste@12345","perfil","COLABORADOR",
            "id",admin.getId(),"empresaId",outsider.getEmpresaId(),"googleSubject","forged","versaoCredencial",999,"googleLoginAutorizado",true));
        mvc.perform(post("/api/v1/auth/cadastrar").header("Authorization",token(admin)).contentType("application/json").content(json.writeValueAsString(body)))
            .andExpect(status().isCreated()).andExpect(jsonPath("$.senhaHash").doesNotExist());
        var registered=em.createQuery("from UsuarioEntity u where u.email='mass-assignment@test.invalid'", UsuarioEntity.class).getSingleResult();
        Assertions.assertEquals(admin.getEmpresaId(), registered.getEmpresaId());
        Assertions.assertNull(registered.getGoogleSubject());
        Assertions.assertFalse(registered.isGoogleLoginAutorizado());
        Assertions.assertNotEquals("SenhaDeTeste@12345", registered.getSenhaHash());
        Assertions.assertTrue(encoder.matches("SenhaDeTeste@12345", registered.getSenhaHash()));
        body.put("nome","x".repeat(101));body.put("email","too-long@test.invalid");
        mvc.perform(post("/api/v1/auth/cadastrar").header("Authorization",token(admin)).contentType("application/json").content(json.writeValueAsString(body))).andExpect(status().isBadRequest());
        body.put("nome","Perfil inválido");body.put("email","bad-profile@test.invalid");body.put("perfil","ROOT");
        mvc.perform(post("/api/v1/auth/cadastrar").header("Authorization",token(admin)).contentType("application/json").content(json.writeValueAsString(body))).andExpect(status().isBadRequest());
    }
    @Test void generalDocumentDownloadDetectsTampering() throws Exception {
        var bytes="%PDF-fixture".getBytes(java.nio.charset.StandardCharsets.UTF_8);
        var file=new org.springframework.mock.web.MockMultipartFile("arquivo","teste.pdf","application/pdf",bytes);
        var response=mvc.perform(multipart("/api/v1/workspace/documentos").file(file).param("projetoObraId",ownProject().toString()).param("titulo","Teste de integridade").param("tipoDocumento","PDF").header("Authorization",token(admin))).andExpect(status().isCreated()).andReturn();
        Long id=json.readTree(response.getResponse().getContentAsString()).get("id").asLong();var document=em.find(DocumentoProjetoEntity.class,id);
        String old=document.getUrlArmazenamento(),tampered=documentStorage.put("corrompido".getBytes(java.nio.charset.StandardCharsets.UTF_8));
        try {document.setUrlArmazenamento(tampered);em.flush();mvc.perform(get("/api/v1/workspace/documentos/"+id+"/arquivo").header("Authorization",token(admin))).andExpect(status().isConflict());}
        finally {document.setUrlArmazenamento(old);documentStorage.delete(tampered);}
    }

    @Test void orderOpeningChecksContractDatesAndDerivesPriorityDeadline() throws Exception {
        var ids=workflow();var body=Map.of("contratoServicoId",ids.get("contract"),"equipeTrabalhoId",ids.get("team"),"descricao","Atendimento urgente","prioridade","URGENTE");
        var created=create("/ordens",body);
        var opened=java.time.OffsetDateTime.parse(created.get("dataAbertura").asText());
        var deadline=java.time.OffsetDateTime.parse(created.get("dataLimiteSla").asText());
        org.junit.jupiter.api.Assertions.assertEquals(12,java.time.Duration.between(opened,deadline).toHours());
        var contract=em.find(ContratoServicoEntity.class,ids.get("contract"));
        contract.setDataInicio(LocalDate.now().minusDays(5));contract.setDataTermino(LocalDate.now().minusDays(1));em.flush();
        mvc.perform(post("/api/v1/workspace/ordens").header("Authorization",token(admin)).contentType("application/json").content(json.writeValueAsString(body))).andExpect(status().isConflict());
        contract.setDataTermino(LocalDate.now().plusDays(5));contract.setDataInicio(LocalDate.now().plusDays(1));em.flush();
        mvc.perform(post("/api/v1/workspace/ordens").header("Authorization",token(admin)).contentType("application/json").content(json.writeValueAsString(body))).andExpect(status().isConflict());
        contract.setDataInicio(LocalDate.now());contract.setAtivo(false);em.flush();
        mvc.perform(post("/api/v1/workspace/ordens").header("Authorization",token(admin)).contentType("application/json").content(json.writeValueAsString(body))).andExpect(status().isConflict());
    }

    @Test void lateClosureRequiresMaterialsJustificationAndAnotherApprover() throws Exception {
        var ids=workflow();var order=em.find(SolicitacaoServicoEntity.class,ids.get("order"));
        order.setStatusOs("EM_ANDAMENTO");order.setDataLimiteSla(java.time.OffsetDateTime.now().minusHours(1));order.setExigeMaterial(true);em.flush();
        String path="/api/v1/workspace/ordens/"+order.getId();
        mvc.perform(patch(path+"/status").header("Authorization",token(admin)).contentType("application/json").content("{\"status\":\"CONCLUIDO\"}")).andExpect(status().isConflict());
        mvc.perform(post(path+"/justificativa").header("Authorization",token(admin)).contentType("application/json").content("{\"justificativa\":\"Atraso por acesso indisponível ao local.\"}")).andExpect(status().isOk());
        mvc.perform(post(path+"/aprovar-encerramento").header("Authorization",token(admin))).andExpect(status().isConflict());
        mvc.perform(post(path+"/aprovar-encerramento").header("Authorization",token(engineer))).andExpect(status().isConflict());
        create("/movimentacoes",Map.of("itemEstoqueId",ids.get("item"),"tipoMovimentacao","CONSUMO_OS","quantidade",1,"ordemServicoId",order.getId(),"chaveOperacao",java.util.UUID.randomUUID().toString()));
        mvc.perform(post(path+"/aprovar-encerramento").header("Authorization",token(outsider))).andExpect(status().isNotFound());
        var otherEngineer=user(admin.getEmpresaId(),"other-closure@test.invalid","ENGENHEIRO");
        mvc.perform(post(path+"/aprovar-encerramento").header("Authorization",token(otherEngineer))).andExpect(status().isForbidden());
        mvc.perform(post(path+"/aprovar-encerramento").header("Authorization",token(engineer)))
            .andExpect(status().isOk()).andExpect(jsonPath("$.statusOs").value("CONCLUIDO")).andExpect(jsonPath("$.aprovadorEncerramentoId").value(engineer.getId()));
        mvc.perform(post(path+"/aprovar-encerramento").header("Authorization",token(engineer))).andExpect(status().isConflict());
    }

    private org.springframework.test.web.servlet.ResultActions purchaseAction(Long id,String action,Object body,UsuarioEntity user) throws Exception {
        return mvc.perform(post("/api/v1/workspace/compras/"+id+"/"+action).header("Authorization",token(user)).contentType("application/json").content(json.writeValueAsString(body)));
    }

    @Test void purchaseRequiresTwoApproversAndReceivesExactlyOnceAtWeightedCost() throws Exception {
        var ids=workflow();var financial=user(admin.getEmpresaId(),"finance-purchase@test.invalid","FINANCEIRO");
        var warehouse=user(admin.getEmpresaId(),"warehouse-purchase@test.invalid","ALMOXARIFE");
        Long supplier=em.find(ContratoServicoEntity.class,ids.get("contract")).getFornecedorB2bId();
        Long id=create("/compras",Map.of("itemEstoqueId",ids.get("item"),"quantidade",10,"justificativa","Reposição para concluir os serviços")).get("id").asLong();
        Long quote=create("/compras/"+id+"/propostas",Map.of("fornecedorB2bId",supplier,"valorProposta",65,"prazoEntregaDias",3)).get("id").asLong();
        mvc.perform(get("/api/v1/workspace/opcoes/propostas-"+id).header("Authorization",token(admin))).andExpect(status().isOk()).andExpect(jsonPath("$[0].id").value(quote));
        purchaseAction(id,"pedido",Map.of(),admin).andExpect(status().isConflict());
        purchaseAction(id,"selecionar",Map.of("cotacaoId",quote),admin).andExpect(status().isOk());
        purchaseAction(id,"aprovar",Map.of("alcada","GESTAO"),financial).andExpect(status().isForbidden());
        purchaseAction(id,"aprovar",Map.of("alcada","GESTAO"),admin).andExpect(status().isOk());
        purchaseAction(id,"aprovar",Map.of("alcada","FINANCEIRO"),admin).andExpect(status().isConflict());
        purchaseAction(id,"receber",Map.of(),warehouse).andExpect(status().isConflict());
        purchaseAction(id,"aprovar",Map.of("alcada","FINANCEIRO"),financial).andExpect(status().isOk()).andExpect(jsonPath("$.status").value("APROVADO"));
        purchaseAction(id,"pedido",Map.of(),admin).andExpect(status().isOk()).andExpect(jsonPath("$.numeroPedido").isNotEmpty());
        purchaseAction(id,"receber",Map.of(),financial).andExpect(status().isForbidden());
        purchaseAction(id,"receber",Map.of(),warehouse).andExpect(status().isOk()).andExpect(jsonPath("$.status").value("RECEBIDO"));
        purchaseAction(id,"receber",Map.of(),warehouse).andExpect(status().isOk());
        var item=em.find(ItemEstoqueEntity.class,ids.get("item"));
        org.junit.jupiter.api.Assertions.assertEquals(0,new BigDecimal("20").compareTo(item.getQuantidadeAtual()));
        org.junit.jupiter.api.Assertions.assertEquals(0,new BigDecimal("5.00").compareTo(item.getCustoUnitarioMedio()));
        org.junit.jupiter.api.Assertions.assertEquals(2L,em.createQuery("select count(m) from MovimentacaoEstoqueEntity m where m.itemEstoqueId=:id",Long.class).setParameter("id",item.getId()).getSingleResult());
        purchaseAction(id,"cancelar",Map.of(),admin).andExpect(status().isConflict());
    }

    @Test void purchaseRejectsCrossTenantActionsAndFreezesSelectedOffers() throws Exception {
        var ids=workflow();Long supplier=em.find(ContratoServicoEntity.class,ids.get("contract")).getFornecedorB2bId();
        Long id=create("/compras",Map.of("itemEstoqueId",ids.get("item"),"quantidade",2,"justificativa","Compra para reparos na obra")).get("id").asLong();
        Long quote=create("/compras/"+id+"/propostas",Map.of("fornecedorB2bId",supplier,"valorProposta",10,"prazoEntregaDias",0)).get("id").asLong();
        var externalAdmin=user(outsider.getEmpresaId(),"purchase-outside@test.invalid","SUPER_ADMIN");
        purchaseAction(id,"selecionar",Map.of("cotacaoId",quote),externalAdmin).andExpect(status().isNotFound());
        mvc.perform(get("/api/v1/workspace/registros/compras").header("Authorization",token(externalAdmin))).andExpect(jsonPath("$.total").value(0));
        mvc.perform(get("/api/v1/workspace/opcoes/propostas-"+id).header("Authorization",token(externalAdmin))).andExpect(jsonPath("$.length()").value(0));
        purchaseAction(id,"selecionar",Map.of("cotacaoId",quote),admin).andExpect(status().isOk());
        purchaseAction(id,"propostas",Map.of("fornecedorB2bId",supplier,"valorProposta",1,"prazoEntregaDias",0),admin).andExpect(status().isConflict());
        purchaseAction(id,"cancelar",Map.of(),admin).andExpect(status().isOk());
        purchaseAction(id,"aprovar",Map.of("alcada","GESTAO"),admin).andExpect(status().isConflict());
    }

    @Test void planReferenceBelongsToTheRevisionAndIsPrivateToTheWork() throws Exception {
        var model = create("/modelador/modelos", Map.of("projetoObraId", ownProject(), "nome", "Modelo com referência"));
        String path = "/api/v1/workspace/modelador/modelos/" + model.get("id").asLong();
        String adminAuth = token(admin);
        var document = modelDocument(List.of(modelElement("wall", "PAREDE")));
        var floor = (Map<?,?>) ((List<?>) document.get("pavimentos")).get(0);
        var save = new java.util.HashMap<String,Object>(Map.of("versao", 0, "nome", "Modelo com referência",
            "documento", document, "motivo", "Referência calibrada"));
        byte[] bytes = "%PDF-1.7 arquivo de teste".getBytes(java.nio.charset.StandardCharsets.UTF_8);
        var revision = new org.springframework.mock.web.MockMultipartFile("revisao", "revisao.json",
            "application/json", json.writeValueAsBytes(save));
        var metadata = new org.springframework.mock.web.MockMultipartFile("referencia", "referencia.json",
            "application/json", json.writeValueAsBytes(Map.of("pavimentoId", floor.get("id"), "pagina", 2,
                "x", -4, "z", -2, "largura", 12, "altura", 8, "calibrada", true)));
        var original = new org.springframework.mock.web.MockMultipartFile("arquivo", "planta.pdf", "application/pdf", bytes);
        var response = mvc.perform(multipart(org.springframework.http.HttpMethod.PUT, path)
                .file(revision).file(metadata).file(original).header("Authorization", adminAuth))
            .andExpect(status().isOk()).andExpect(jsonPath("$.referencia.pagina").value(2))
            .andExpect(jsonPath("$.referencia.arquivoKey").doesNotExist()).andReturn();
        var saved = json.readTree(response.getResponse().getContentAsString());
        String historyFile = path + "/revisoes/2/referencia";
        mvc.perform(get(historyFile).header("Authorization", token(engineer)))
            .andExpect(status().isOk()).andExpect(content().bytes(bytes));
        mvc.perform(get(historyFile).header("Authorization", token(outsider))).andExpect(status().isNotFound());
        var client = user(admin.getEmpresaId(), "referencia-cliente@test.invalid", "CLIENTE");
        mvc.perform(get(historyFile).header("Authorization", token(client))).andExpect(status().isForbidden());
        mvc.perform(get(path + "/revisoes/1/referencia").header("Authorization", adminAuth))
            .andExpect(status().isNotFound());
        save.put("versao", saved.get("versao").asLong());
        save.put("removerReferencia", true);
        var removed = mvc.perform(put(path).header("Authorization", adminAuth).contentType("application/json")
                .content(json.writeValueAsString(save)))
            .andExpect(status().isOk()).andExpect(jsonPath("$.revisao").value(3))
            .andExpect(jsonPath("$.referencia").doesNotExist()).andReturn();
        mvc.perform(get(historyFile).header("Authorization", adminAuth)).andExpect(content().bytes(bytes));
        long revisionId = em.createQuery("select r.id from ModeloRevisaoEntity r where r.modeloId=:id and r.numero=2", Long.class)
            .setParameter("id", model.get("id").asLong()).getSingleResult();
        mvc.perform(post(path + "/restaurar").header("Authorization", adminAuth).contentType("application/json")
                .content(json.writeValueAsString(Map.of("versao", json.readTree(removed.getResponse().getContentAsString())
                    .get("versao").asLong(), "revisaoId", revisionId, "motivo", "Repor referência"))))
            .andExpect(status().isOk()).andExpect(jsonPath("$.referencia.calibrada").value(true));
        mvc.perform(get(path + "/revisoes/4/referencia").header("Authorization", adminAuth))
            .andExpect(status().isOk()).andExpect(content().bytes(bytes));
    }

    @Test void serverDraftsArePrivateVersionedAndSeparateFromOfficialRevisions() throws Exception {
        long id = create("/modelador/modelos", Map.of("projetoObraId", ownProject(), "nome", "Modelo com rascunho")).get("id").asLong();
        String modelPath = "/api/v1/workspace/modelador/modelos/" + id;
        String draftPath = modelPath + "/rascunho";
        String adminAuth = token(admin), otherSession = token(admin), engineerAuth = token(engineer);
        var document = modelDocument(List.of(modelElement("draft-wall", "PAREDE")));
        var request = new java.util.HashMap<String,Object>(Map.of("versaoBase", 0, "nome", "Rascunho A", "documento", document));
        var created = mvc.perform(put(draftPath).header("Authorization", adminAuth)
            .contentType("application/json").content(json.writeValueAsString(request)))
            .andExpect(status().isOk()).andReturn();
        String firstToken = json.readTree(created.getResponse().getContentAsString()).get("token").asText();
        mvc.perform(get(draftPath).header("Authorization", otherSession))
            .andExpect(status().isOk()).andExpect(jsonPath("$.documento.elementos.length()").value(1));
        mvc.perform(get(draftPath).header("Authorization", engineerAuth)).andExpect(status().isNoContent());
        mvc.perform(get(draftPath).header("Authorization", token(outsider))).andExpect(status().isNotFound());
        mvc.perform(get(modelPath).header("Authorization", adminAuth))
            .andExpect(jsonPath("$.revisao").value(1)).andExpect(jsonPath("$.documento.elementos.length()").value(0));
        mvc.perform(put(draftPath).header("Authorization", engineerAuth)
            .contentType("application/json").content(json.writeValueAsString(request))).andExpect(status().isOk());
        request.put("token", firstToken);
        var updated = mvc.perform(put(draftPath).header("Authorization", otherSession)
            .contentType("application/json").content(json.writeValueAsString(request)))
            .andExpect(status().isOk()).andReturn();
        String latestToken = json.readTree(updated.getResponse().getContentAsString()).get("token").asText();
        mvc.perform(put(draftPath).header("Authorization", adminAuth)
            .contentType("application/json").content(json.writeValueAsString(request))).andExpect(status().isConflict());
        mvc.perform(delete(draftPath).param("token", firstToken).header("Authorization", adminAuth))
            .andExpect(status().isConflict());
        mvc.perform(put(modelPath).header("Authorization", adminAuth).contentType("application/json")
            .content(json.writeValueAsString(Map.of("versao", 0, "nome", "Modelo com rascunho",
                "documento", document, "motivo", "Revisão oficial", "rascunhoToken", latestToken))))
            .andExpect(status().isOk()).andExpect(jsonPath("$.revisao").value(2));
        mvc.perform(get(draftPath).header("Authorization", adminAuth)).andExpect(status().isNoContent());
        mvc.perform(get(draftPath).header("Authorization", engineerAuth))
            .andExpect(status().isOk()).andExpect(jsonPath("$.nome").value("Rascunho A"));
    }

    @Test void publishedPlansFollowUnitLinksAcrossProjectsAndProtectRevisionFrames() throws Exception {
        Long firstProject = ownProject();
        project(admin.getEmpresaId(), engineer.getId(), "Segunda obra do cliente");
        Long secondProject = em.createQuery("select p.id from ProjetoObraEntity p where p.nome=:name", Long.class)
            .setParameter("name", "Segunda obra do cliente").getSingleResult();
        var customer = user(admin.getEmpresaId(), "plantas-cliente@test.invalid", "CLIENTE");
        var otherCustomer = user(admin.getEmpresaId(), "outro-cliente@test.invalid", "CLIENTE");
        String adminAuth = token(admin), customerAuth = token(customer), otherAuth = token(otherCustomer);
        long firstUnit = create("/unidades", Map.of("projetoObraId", firstProject, "codigoUnidade", "A1",
            "areaPrivativaM2", 50, "valorTabela", 100)).get("id").asLong();
        long secondUnit = create("/unidades", Map.of("projetoObraId", secondProject, "codigoUnidade", "B1",
            "areaPrivativaM2", 60, "valorTabela", 100)).get("id").asLong();
        long firstAccess = create("/acessos", Map.of("usuarioId", customer.getId(), "projetoObraId", firstProject,
            "unidadeImobiliariaId", firstUnit)).get("id").asLong();
        create("/acessos", Map.of("usuarioId", customer.getId(), "projetoObraId", secondProject,
            "unidadeImobiliariaId", secondUnit));
        String internal = "/api/v1/workspace/modelador/modelos/";
        String firstPortal = "/api/v1/portal/unidades/" + firstUnit + "/plantas";
        String secondPortal = "/api/v1/portal/unidades/" + secondUnit + "/plantas";
        long first = create("/modelador/modelos", Map.of("projetoObraId", firstProject, "nome", "Planta A")).get("id").asLong();
        long alternative = create("/modelador/modelos", Map.of("projetoObraId", firstProject, "nome", "Alternativa A")).get("id").asLong();
        long second = create("/modelador/modelos", Map.of("projetoObraId", secondProject, "nome", "Planta B")).get("id").asLong();
        mvc.perform(get(firstPortal).header("Authorization", customerAuth))
            .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(0));
        mvc.perform(patch(internal + first + "/publicacao").header("Authorization", adminAuth)
            .contentType("application/json").content(json.writeValueAsString(Map.of("versao", 0, "unidadeId", secondUnit))))
            .andExpect(status().isBadRequest());
        for (long model : new long[]{first, alternative, second}) {
            long unit = model == second ? secondUnit : firstUnit;
            mvc.perform(patch(internal + model + "/publicacao").header("Authorization", adminAuth)
                .contentType("application/json").content(json.writeValueAsString(Map.of("versao", 0, "unidadeId", unit))))
                .andExpect(status().isOk()).andExpect(jsonPath("$.unidadePublicadaId").value(unit));
        }
        mvc.perform(get(firstPortal).header("Authorization", customerAuth))
            .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(2));
        mvc.perform(get(secondPortal + "/" + second).header("Authorization", customerAuth))
            .andExpect(status().isOk()).andExpect(jsonPath("$.documento.pavimentos[0].nome").value("Térreo"));
        mvc.perform(get(firstPortal + "/" + first).header("Authorization", otherAuth)).andExpect(status().isNotFound());
        mvc.perform(get(firstPortal + "/" + second).header("Authorization", customerAuth)).andExpect(status().isNotFound());
        var edited = modelSave(first, 1, modelDocument(java.util.List.of(modelElement("wall-1", "PAREDE"))));
        org.junit.jupiter.api.Assertions.assertEquals(2, edited.get("revisao").asInt());
        long editedVersion = edited.get("versao").asLong();
        mvc.perform(get(firstPortal + "/" + first).header("Authorization", customerAuth))
            .andExpect(status().isOk()).andExpect(jsonPath("$.revisao").value(1))
            .andExpect(jsonPath("$.nome").value("Planta A"))
            .andExpect(jsonPath("$.documento.elementos.length()").value(0));
        mvc.perform(patch(internal + first + "/publicacao").header("Authorization", adminAuth)
            .contentType("application/json").content(json.writeValueAsString(Map.of(
                "versao", editedVersion, "unidadeId", firstUnit, "revisao", 999))))
            .andExpect(status().isBadRequest());
        var republished = mvc.perform(patch(internal + first + "/publicacao").header("Authorization", adminAuth)
            .contentType("application/json").content(json.writeValueAsString(Map.of(
                "versao", editedVersion, "unidadeId", firstUnit, "revisao", 2))))
            .andExpect(status().isOk()).andExpect(jsonPath("$.revisaoPublicada").value(2)).andReturn();
        long republishedVersion = json.readTree(republished.getResponse().getContentAsString()).get("versao").asLong();
        mvc.perform(get(firstPortal + "/" + first).header("Authorization", customerAuth))
            .andExpect(status().isOk()).andExpect(jsonPath("$.revisao").value(2))
            .andExpect(jsonPath("$.documento.elementos.length()").value(1));
        mvc.perform(get(internal + first + "/publicacoes").header("Authorization", adminAuth))
            .andExpect(status().isOk()).andExpect(jsonPath("$.total").value(2))
            .andExpect(jsonPath("$.items[0].revisao").value(2))
            .andExpect(jsonPath("$.items[0].autor").value(admin.getNome()))
            .andExpect(jsonPath("$.items[0].unidadeCodigo").value("A1"));
        mvc.perform(get(internal + first + "/publicacoes").header("Authorization", token(engineer)))
            .andExpect(status().isForbidden());
        mvc.perform(get(internal + first + "/revisoes/1").header("Authorization", adminAuth))
            .andExpect(status().isOk()).andExpect(jsonPath("$.documento.pavimentos.length()").value(1));
        mvc.perform(get(internal + first + "/revisoes/1").header("Authorization", customerAuth)).andExpect(status().isForbidden());
        mvc.perform(get(internal + first + "/revisoes/1").header("Authorization", token(outsider))).andExpect(status().isNotFound());
        mvc.perform(patch(internal + first + "/status").header("Authorization", adminAuth)
            .contentType("application/json").content(json.writeValueAsString(Map.of(
                "versao", republishedVersion, "arquivado", true)))).andExpect(status().isOk());
        mvc.perform(get(firstPortal + "/" + first).header("Authorization", customerAuth)).andExpect(status().isNotFound());
        mvc.perform(delete("/api/v1/workspace/acessos/" + firstAccess).header("Authorization", adminAuth))
            .andExpect(status().isNoContent());
        mvc.perform(get(firstPortal + "/" + alternative).header("Authorization", customerAuth)).andExpect(status().isNotFound());
        mvc.perform(get(secondPortal + "/" + second).header("Authorization", customerAuth)).andExpect(status().isOk());
    }

    @Test void duplicateModelNamesReturnConflictWithoutLosingTheDraftOrCreatingHistory() throws Exception {
        Long project=em.createQuery("select p.id from ProjetoObraEntity p where p.empresaId=:t",Long.class).setParameter("t",admin.getEmpresaId()).getSingleResult();
        String auth=token(admin);
        var first=mvc.perform(post("/api/v1/workspace/modelador/modelos").header("Authorization",auth).contentType("application/json").content(json.writeValueAsString(Map.of("projetoObraId",project,"nome","Modelo existente")))).andExpect(status().isCreated()).andReturn();
        var original=json.readTree(first.getResponse().getContentAsString());
        var second=mvc.perform(post("/api/v1/workspace/modelador/modelos").header("Authorization",auth).contentType("application/json").content(json.writeValueAsString(Map.of("projetoObraId",project,"nome","Modelo alternativo")))).andExpect(status().isCreated()).andReturn();
        var alternative=json.readTree(second.getResponse().getContentAsString());long id=alternative.get("id").asLong();
        var data=new java.util.LinkedHashMap<String,Object>();data.put("versao",alternative.get("versao").asLong());data.put("nome","Modelo existente");data.put("documento",original.get("documento"));data.put("motivo","Importação com nome repetido");
        mvc.perform(put("/api/v1/workspace/modelador/modelos/"+id).header("Authorization",auth).contentType("application/json").content(json.writeValueAsString(data)))
            .andExpect(status().isConflict()).andExpect(jsonPath("$.detail").value("Já existe um modelo com esse nome na obra. Escolha outro nome para salvar."));
        org.junit.jupiter.api.Assertions.assertEquals("Modelo alternativo",em.find(ModeloObraEntity.class,id).getNome());
        org.junit.jupiter.api.Assertions.assertEquals(1L,em.createQuery("select count(r) from ModeloRevisaoEntity r where r.modeloId=:id",Long.class).setParameter("id",id).getSingleResult());
        data.put("nome","Importação renomeada");
        mvc.perform(put("/api/v1/workspace/modelador/modelos/"+id).header("Authorization",auth).contentType("application/json").content(json.writeValueAsString(data)))
            .andExpect(status().isOk()).andExpect(jsonPath("$.revisao").value(2));
    }

    @Test void selectingAProfileCannotPromoteTheAuthenticatedAccount() throws Exception {
        mvc.perform(post("/api/v1/auth/login").contentType("application/json").content(json.writeValueAsString(Map.of("email",engineer.getEmail(),"senha","SenhaDeTeste@12345","perfil","SUPER_ADMIN"))))
            .andExpect(status().isUnauthorized());
        mvc.perform(post("/api/v1/auth/login").contentType("application/json").content(json.writeValueAsString(Map.of("email",engineer.getEmail(),"senha","SenhaDeTeste@12345","perfil","ENGENHEIRO"))))
            .andExpect(status().isOk()).andExpect(jsonPath("$.perfil").value("ENGENHEIRO"));
    }

    @Test void failedLoginBudgetLocksOnlyTheTargetAccount() throws Exception {
        for (int attempt = 0; attempt < 5; attempt++) {
            String clientIp = "192.0.2." + (attempt + 1);
            mvc.perform(post("/api/v1/auth/login").contentType("application/json")
                    .with(request -> { request.setRemoteAddr(clientIp); return request; })
                    .content(json.writeValueAsString(Map.of("email",admin.getEmail(),"senha","senha-incorreta"))))
                .andExpect(status().isUnauthorized());
        }
        em.flush();
        Assertions.assertEquals(5, admin.getTentativasLoginFalhas());
        Assertions.assertTrue(admin.getBloqueadoAte().isAfter(java.time.OffsetDateTime.now()));
        mvc.perform(post("/api/v1/auth/login").contentType("application/json")
                .content(json.writeValueAsString(Map.of("email",admin.getEmail(),"senha","SenhaDeTeste@12345"))))
            .andExpect(status().isUnauthorized());
        mvc.perform(post("/api/v1/auth/login").contentType("application/json")
                .content(json.writeValueAsString(Map.of("email",engineer.getEmail(),"senha","SenhaDeTeste@12345"))))
            .andExpect(status().isOk());
    }

    @Test void expiredAccountLockIsClearedOnSuccessfulLogin() throws Exception {
        admin.setTentativasLoginFalhas(5);
        admin.setBloqueadoAte(java.time.OffsetDateTime.now().minusMinutes(1));
        em.flush();

        mvc.perform(post("/api/v1/auth/login").contentType("application/json")
                .content(json.writeValueAsString(Map.of("email",admin.getEmail(),"senha","SenhaDeTeste@12345"))))
            .andExpect(status().isOk());

        Assertions.assertEquals(0, admin.getTentativasLoginFalhas());
        Assertions.assertNull(admin.getBloqueadoAte());
    }

    @Test void invitationsReserveSeatsAndCannotChangeTenantOrRoleDuringAcceptance() throws Exception {
        var l=new LicencaEmpresaEntity();l.setEmpresaId(admin.getEmpresaId());l.setLimiteUsuarios(3);em.persist(l);em.flush();
        String auth=token(admin);
        var invitation=mvc.perform(post("/api/v1/workspace/convites").header("Authorization",auth).contentType("application/json")
            .content("{\"email\":\"invited@test.invalid\",\"perfil\":\"CLIENTE\"}")).andExpect(status().isCreated()).andReturn();
        String raw=json.readTree(invitation.getResponse().getContentAsString()).get("token").asText();
        mvc.perform(post("/api/v1/workspace/convites").header("Authorization",auth).contentType("application/json")
            .content("{\"email\":\"another@test.invalid\",\"perfil\":\"CLIENTE\"}")).andExpect(status().isConflict());
        String accept=json.writeValueAsString(Map.of("token",raw,"nome","Convidado de teste","senha","SenhaDoConvidado@12345","empresaId",outsider.getEmpresaId(),"perfil","SUPER_ADMIN"));
        mvc.perform(post("/api/v1/auth/aceitar-convite").contentType("application/json").content(accept)).andExpect(status().isNoContent());
        var invited=em.createQuery("select u from UsuarioEntity u where u.email='invited@test.invalid'",UsuarioEntity.class).getSingleResult();
        org.junit.jupiter.api.Assertions.assertEquals(admin.getEmpresaId(),invited.getEmpresaId());
        org.junit.jupiter.api.Assertions.assertEquals("CLIENTE",invited.getPerfil());
        mvc.perform(post("/api/v1/auth/aceitar-convite").contentType("application/json").content(accept)).andExpect(status().isBadRequest());
        mvc.perform(get("/api/v1/workspace/convites").header("Authorization",auth)).andExpect(status().isOk()).andExpect(jsonPath("$[0].tokenHash").doesNotExist());
    }

    @Test void companyExportIsReauthenticatedAndNeverLeaksOtherTenantsOrCredentials() throws Exception {
        String auth=token(admin);
        mvc.perform(post("/api/v1/workspace/exportar").header("Authorization",token(engineer)).contentType("application/json").content("{\"senha\":\"SenhaDeTeste@12345\"}")).andExpect(status().isForbidden());
        mvc.perform(post("/api/v1/workspace/exportar").header("Authorization",auth).contentType("application/json").content("{\"senha\":\"errada\"}")).andExpect(status().isBadRequest());
        var result=mvc.perform(post("/api/v1/workspace/exportar").header("Authorization",auth).contentType("application/json").content("{\"senha\":\"SenhaDeTeste@12345\"}"))
            .andExpect(status().isOk()).andExpect(header().string("Content-Type","application/zip")).andReturn();
        var zip=new java.util.zip.ZipInputStream(new java.io.ByteArrayInputStream(result.getResponse().getContentAsByteArray()));
        StringBuilder content=new StringBuilder();java.util.zip.ZipEntry entry;while((entry=zip.getNextEntry())!=null){content.append(new String(zip.readAllBytes(),java.nio.charset.StandardCharsets.UTF_8));}
        org.junit.jupiter.api.Assertions.assertTrue(content.toString().contains("Obra da empresa A"));
        org.junit.jupiter.api.Assertions.assertFalse(content.toString().contains("Obra da empresa B"));
        org.junit.jupiter.api.Assertions.assertFalse(content.toString().contains(outsider.getEmail()));
        org.junit.jupiter.api.Assertions.assertFalse(content.toString().contains("senhaHash"));
        org.junit.jupiter.api.Assertions.assertFalse(content.toString().contains(admin.getSenhaHash()));
    }

    @Test void projectAndModelLimitsAreCheckedByServer() throws Exception {
        var l=new LicencaEmpresaEntity();l.setEmpresaId(admin.getEmpresaId());l.setLimiteProjetos(1);l.setLimiteModelos(1);em.persist(l);em.flush();
        String auth=token(admin);
        mvc.perform(post("/api/v1/workspace/projetos").header("Authorization",auth).contentType("application/json")
            .content(json.writeValueAsString(Map.of("nome","Outra obra","engenheiroResponsavelId",engineer.getId(),"areaTotalM2",10,"vgvEstimado",10,"dataInicio",LocalDate.now(),"dataPrevisaoFim",LocalDate.now().plusDays(30))))).andExpect(status().isConflict());
        Long project=em.createQuery("select p.id from ProjetoObraEntity p where p.empresaId=:t",Long.class).setParameter("t",admin.getEmpresaId()).getSingleResult();
        String body=json.writeValueAsString(Map.of("projetoObraId",project,"nome","Modelo limite"));
        mvc.perform(post("/api/v1/workspace/modelador/modelos").header("Authorization",auth).contentType("application/json").content(body)).andExpect(status().isCreated());
        mvc.perform(post("/api/v1/workspace/modelador/modelos").header("Authorization",auth).contentType("application/json").content(body)).andExpect(status().isConflict());
    }

    @Test void passwordLoginWorksWithoutSecondFactorAndRemovedEndpointsAreUnavailable() throws Exception {
        em.createNativeQuery("insert into usuario_mfa (usuario_id,segredo_cifrado,ativo,expira_em) values (:id,:secret,true,:expires)")
            .setParameter("id",admin.getId()).setParameter("secret","legacy-secret-not-consumed")
            .setParameter("expires",java.time.OffsetDateTime.now().plusDays(1)).executeUpdate();
        mvc.perform(post("/api/v1/auth/login").contentType("application/json").content(json.writeValueAsString(Map.of("email",admin.getEmail(),"senha","SenhaDeTeste@12345"))))
            .andExpect(status().isOk()).andExpect(jsonPath("$.token").isNotEmpty());
        mvc.perform(get("/api/v1/workspace/mfa").header("Authorization",token(admin))).andExpect(status().isNotFound());
        mvc.perform(post("/api/v1/workspace/mfa/preparar").header("Authorization",token(admin)).contentType("application/json").content("{}"))
            .andExpect(status().isNotFound());
    }

    @Test void individualSessionRevocationCannotAffectAnotherUser() throws Exception {
        String first=token(admin),second=token(admin),other=token(outsider);
        String id=jwt.sessionId(second.substring(7)),outsideId=jwt.sessionId(other.substring(7));
        mvc.perform(get("/api/v1/workspace/minhas-sessoes").header("Authorization",first))
            .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(2));
        mvc.perform(delete("/api/v1/workspace/minhas-sessoes/"+outsideId).header("Authorization",first)).andExpect(status().isNotFound());
        mvc.perform(delete("/api/v1/workspace/minhas-sessoes/"+id).header("Authorization",first)).andExpect(status().isNoContent());
        mvc.perform(get("/api/v1/workspace/sessao").header("Authorization",second)).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/v1/workspace/sessao").header("Authorization",first)).andExpect(status().isOk());
        mvc.perform(post("/api/v1/workspace/minhas-sessoes/sair").header("Authorization",first)).andExpect(status().isNoContent());
        mvc.perform(get("/api/v1/workspace/sessao").header("Authorization",first)).andExpect(status().isUnauthorized());
    }

    @Test void supportRequestsArePrivateAndRequireExplicitAdministrativeResponse() throws Exception {
        String owner=token(engineer),administrator=token(admin),outside=token(outsider);
        var response=mvc.perform(post("/api/v1/workspace/atendimento").header("Authorization",owner).contentType("application/json")
            .content("{\"categoria\":\"EXCLUSAO\",\"assunto\":\"Meus dados\",\"descricao\":\"Solicito análise dos meus dados.\"}"))
            .andExpect(status().isCreated()).andExpect(jsonPath("$.status").value("ABERTO")).andReturn();
        long id=json.readTree(response.getResponse().getContentAsString()).get("id").asLong();
        mvc.perform(get("/api/v1/workspace/atendimento").header("Authorization",outside)).andExpect(jsonPath("$.length()").value(0));
        mvc.perform(get("/api/v1/workspace/atendimento").header("Authorization",owner)).andExpect(jsonPath("$.length()").value(1));
        String body="{\"status\":\"EM_ANALISE\",\"resposta\":\"Recebido para análise.\",\"versao\":0}";
        mvc.perform(patch("/api/v1/workspace/atendimento/"+id).header("Authorization",owner).contentType("application/json").content(body)).andExpect(status().isForbidden());
        mvc.perform(patch("/api/v1/workspace/atendimento/"+id).header("Authorization",administrator).contentType("application/json").content(body))
            .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("EM_ANALISE"));
        mvc.perform(patch("/api/v1/workspace/atendimento/"+id).header("Authorization",administrator).contentType("application/json").content(body)).andExpect(status().isConflict());
        org.junit.jupiter.api.Assertions.assertNotNull(em.find(UsuarioEntity.class,engineer.getId()));
    }

    @Test void recoveryTokenIsSingleUseAndInvalidatesPreviousSessions() throws Exception {
        String raw="A".repeat(43),old=token(admin);
        em.persist(PasswordResetEntity.builder().tokenHash(br.com.obra360.application.service.PasswordRecoveryService.hash(raw)).usuarioId(admin.getId()).criadoEm(java.time.OffsetDateTime.now()).expiraEm(java.time.OffsetDateTime.now().plusMinutes(15)).usado(false).build());em.flush();
        String body=json.writeValueAsString(Map.of("token",raw,"senha","NovaSenhaRecuperada@12345"));
        mvc.perform(post("/api/v1/auth/redefinir").contentType("application/json").content(body)).andExpect(status().isNoContent());
        mvc.perform(get("/api/v1/workspace/sessao").header("Authorization",old)).andExpect(status().isUnauthorized());
        mvc.perform(post("/api/v1/auth/redefinir").contentType("application/json").content(body)).andExpect(status().isBadRequest());
        mvc.perform(post("/api/v1/auth/login").contentType("application/json").content(json.writeValueAsString(Map.of("email",admin.getEmail(),"senha","NovaSenhaRecuperada@12345")))).andExpect(status().isOk());
    }
    @Test void unconfiguredServicesNeverFabricateResponses() throws Exception {
        mvc.perform(post("/api/v1/workspace/integracoes/ia").header("Authorization",token(admin)).header("X-Idempotency-Key",java.util.UUID.randomUUID().toString()).contentType("application/json").content("{\"pergunta\":\"Teste\",\"autorizaEnvio\":true}")).andExpect(status().isServiceUnavailable());
        mvc.perform(post("/api/v1/workspace/integracoes/ia").header("Authorization",token(admin)).header("X-Idempotency-Key",java.util.UUID.randomUUID().toString()).contentType("application/json").content("{\"pergunta\":\"Teste\",\"autorizaEnvio\":false}")).andExpect(status().isBadRequest());
        mvc.perform(post("/api/v1/auth/recuperar").contentType("application/json").content("{\"email\":\"missing@test.invalid\"}")).andExpect(status().isServiceUnavailable());
        mvc.perform(post("/api/v1/auth/google").contentType("application/json").content("{\"credential\":\"forged\"}")).andExpect(status().isServiceUnavailable());
    }
    @Test void customerPortalRequiresExplicitUnitBindingAndRevocationIsImmediate() throws Exception {
        var customer=user(admin.getEmpresaId(),"customer@test.invalid","CLIENTE");Long project=em.createQuery("select p.id from ProjetoObraEntity p where p.empresaId=:t",Long.class).setParameter("t",admin.getEmpresaId()).getSingleResult();
        Long own=create("/unidades",Map.of("projetoObraId",project,"codigoUnidade","PRIVATE-101","areaPrivativaM2",50,"valorTabela",100)).get("id").asLong();
        Long other=create("/unidades",Map.of("projetoObraId",project,"codigoUnidade","PRIVATE-202","areaPrivativaM2",50,"valorTabela",200)).get("id").asLong();
        Long access=create("/acessos",Map.of("usuarioId",customer.getId(),"projetoObraId",project,"unidadeImobiliariaId",own)).get("id").asLong();
        mvc.perform(get("/api/v1/portal").header("Authorization",token(customer))).andExpect(status().isOk()).andExpect(jsonPath("$.unidades.length()").value(1)).andExpect(jsonPath("$.unidades[0].codigo").value("PRIVATE-101"));
        mvc.perform(get("/api/v1/workspace/registros/unidades").header("Authorization",token(customer))).andExpect(status().isForbidden());
        mvc.perform(post("/api/v1/portal/chamados").header("Authorization",token(customer)).contentType("application/json").content(json.writeValueAsString(Map.of("unidadeId",other,"descricao","Teste","categoria","Teste")))).andExpect(status().isNotFound());
        mvc.perform(post("/api/v1/portal/chamados").header("Authorization",token(customer)).contentType("application/json").content(json.writeValueAsString(Map.of("unidadeId",own,"descricao","Teste","categoria","Teste")))).andExpect(status().isCreated()).andExpect(jsonPath("$.usuarioClienteId").value(customer.getId()));
        mvc.perform(delete("/api/v1/workspace/acessos/"+access).header("Authorization",token(admin))).andExpect(status().isNoContent());
        mvc.perform(get("/api/v1/portal").header("Authorization",token(customer))).andExpect(jsonPath("$.unidades.length()").value(0));
    }
    @Test void brokerCannotReserveAnUnavailableUnitAndInvestorDoesNotGetPrivateUnits() throws Exception {
        var broker=user(admin.getEmpresaId(),"broker@test.invalid","CORRETOR");var investor=user(admin.getEmpresaId(),"investor@test.invalid","INVESTIDOR");Long project=em.createQuery("select p.id from ProjetoObraEntity p where p.empresaId=:t",Long.class).setParameter("t",admin.getEmpresaId()).getSingleResult();
        Long unit=create("/unidades",Map.of("projetoObraId",project,"codigoUnidade","BROKER-101","areaPrivativaM2",50,"valorTabela",100)).get("id").asLong();create("/acessos",Map.of("usuarioId",broker.getId(),"projetoObraId",project));create("/acessos",Map.of("usuarioId",investor.getId(),"projetoObraId",project));
        mvc.perform(post("/api/v1/portal/unidades/"+unit+"/reservar").header("Authorization",token(broker))).andExpect(status().isOk());
        mvc.perform(post("/api/v1/portal/unidades/"+unit+"/reservar").header("Authorization",token(broker))).andExpect(status().isConflict());
        mvc.perform(get("/api/v1/portal").header("Authorization",token(investor))).andExpect(status().isOk()).andExpect(jsonPath("$.unidades.length()").value(0)).andExpect(jsonPath("$.projetos.length()").value(1)).andExpect(jsonPath("$.projetos[0].vgvEstimado").doesNotExist());
    }
    @Test void supplierCannotSubmitProposalUsingAnotherAccountsBinding() throws Exception {
        var ids=workflow();var supplierUser=user(admin.getEmpresaId(),"supplier@test.invalid","FORNECEDOR");Long supplierId=em.createQuery("select f.id from FornecedorB2BEntity f where f.empresaId=:t",Long.class).setParameter("t",admin.getEmpresaId()).getSingleResult();Long access=create("/acessos",Map.of("usuarioId",supplierUser.getId(),"projetoObraId",ids.get("project"),"fornecedorB2bId",supplierId)).get("id").asLong();
        Long request=create("/compras",Map.of("itemEstoqueId",ids.get("item"),"quantidade",5,"justificativa","Reposição de material para a obra." )).get("id").asLong();
        var proposal=Map.of("acessoId",access,"requisicaoId",request,"valor",10,"prazoDias",2);
        mvc.perform(post("/api/v1/portal/propostas").header("Authorization",token(supplierUser)).contentType("application/json").content(json.writeValueAsString(proposal))).andExpect(status().isCreated()).andExpect(jsonPath("$.fornecedorB2bId").value(supplierId));
        mvc.perform(post("/api/v1/portal/propostas").header("Authorization",token(supplierUser)).contentType("application/json").content(json.writeValueAsString(Map.of("acessoId",access+100000,"requisicaoId",request,"valor",10,"prazoDias",2)))).andExpect(status().isNotFound());
        mvc.perform(get("/api/v1/portal").header("Authorization",token(supplierUser))).andExpect(status().isOk()).andExpect(jsonPath("$.contratos.length()").value(1)).andExpect(jsonPath("$.cotacoes.length()").value(1));
    }

    private com.fasterxml.jackson.databind.JsonNode create(String path,Object body) throws Exception {
        return json.readTree(mvc.perform(post("/api/v1/workspace"+path).header("Authorization",token(admin))
            .contentType("application/json").content(json.writeValueAsString(body))).andExpect(status().isCreated()).andReturn().getResponse().getContentAsString());
    }
    private Map<String,Long> workflow() throws Exception {
        Long projectId=em.createQuery("select p.id from ProjetoObraEntity p where p.empresaId=:tenant",Long.class).setParameter("tenant",admin.getEmpresaId()).getSingleResult();
        Long supplier=create("/fornecedores",Map.of("cnpj","12345678000190","razaoSocial","Fornecedor de teste","categoriaFornecimento","INSUMOS")).get("id").asLong();
        Long contract=create("/contratos",Map.of("projetoObraId",projectId,"fornecedorB2bId",supplier,"numeroContrato","CT-TESTE","valorTotal",1000,"retencaoTecnicaPct",0,"tempoLimiteSlaHoras",48,"dataInicio",LocalDate.now().toString(),"dataTermino",LocalDate.now().plusDays(30).toString())).get("id").asLong();
        Long team=create("/equipes",Map.of("projetoObraId",projectId,"liderEncarregadoId",engineer.getId(),"nomeEquipe","Equipe de teste","especialidade","ALVENARIA","quantidadeOperarios",3)).get("id").asLong();
        Long item=create("/estoque",Map.of("projetoObraId",projectId,"sku","TEST-01","nome","Material teste","categoria","Insumos","unidadeMedida","kg","estoqueMinimo",5,"custoUnitarioMedio",3.50)).get("id").asLong();
        create("/movimentacoes",Map.of("itemEstoqueId",item,"tipoMovimentacao","ENTRADA","quantidade",10,"chaveOperacao",java.util.UUID.randomUUID().toString()));
        Long order=create("/ordens",Map.of("contratoServicoId",contract,"equipeTrabalhoId",team,"descricao","Serviço de teste","prioridade","MEDIA","dataLimiteSla",java.time.OffsetDateTime.now().plusDays(2).toString())).get("id").asLong();
        return Map.of("project",projectId,"contract",contract,"team",team,"item",item,"order",order);
    }

    @Test void completeWorkOrderConsumptionFlowIsAtomicAuditedAndIdempotent() throws Exception {
        var ids=workflow();String key=java.util.UUID.randomUUID().toString();
        var consumption=Map.of("itemEstoqueId",ids.get("item"),"tipoMovimentacao","CONSUMO_OS","quantidade",4,"ordemServicoId",ids.get("order"),"chaveOperacao",key);
        Long first=create("/movimentacoes",consumption).get("id").asLong();
        org.junit.jupiter.api.Assertions.assertEquals(first,create("/movimentacoes",consumption).get("id").asLong());
        mvc.perform(get("/api/v1/workspace/registros/estoque").header("Authorization",token(admin)))
            .andExpect(jsonPath("$.items[0].quantidadeAtual").value(6));
        mvc.perform(get("/api/v1/workspace/registros/consumos").header("Authorization",token(admin)))
            .andExpect(jsonPath("$.total").value(1)).andExpect(jsonPath("$.items[0].custoTotalInsumo").value(14));
        mvc.perform(get("/api/v1/workspace/registros/movimentacoes").header("Authorization",token(admin))).andExpect(jsonPath("$.total").value(2));
        for(String state:new String[]{"EM_ANDAMENTO","CONCLUIDO"}) mvc.perform(patch("/api/v1/workspace/ordens/"+ids.get("order")+"/status").header("Authorization",token(admin)).contentType("application/json").content(json.writeValueAsString(Map.of("status",state))))
            .andExpect(status().isOk()).andExpect(jsonPath("$.statusOs").value(state));
        mvc.perform(get("/api/v1/workspace/resumo").header("Authorization",token(admin))).andExpect(status().isOk())
            .andExpect(jsonPath("$.ordensAbertas").value(0)).andExpect(jsonPath("$.custoConsumido").value(14));
        org.junit.jupiter.api.Assertions.assertTrue(em.createQuery("select count(l) from LogAuditoriaEntity l where l.empresaId=:t",Long.class).setParameter("t",admin.getEmpresaId()).getSingleResult()>=8);
    }
    @Test void negativeStockClosedOrdersAndCrossCompanyOperationsAreRejected() throws Exception {
        var ids=workflow();
        mvc.perform(post("/api/v1/workspace/movimentacoes").header("Authorization",token(admin)).contentType("application/json").content(json.writeValueAsString(Map.of("itemEstoqueId",ids.get("item"),"tipoMovimentacao","SAIDA","quantidade",11,"chaveOperacao",java.util.UUID.randomUUID().toString())))).andExpect(status().isConflict());
        mvc.perform(post("/api/v1/workspace/movimentacoes").header("Authorization",token(outsider)).contentType("application/json").content(json.writeValueAsString(Map.of("itemEstoqueId",ids.get("item"),"tipoMovimentacao","SAIDA","quantidade",1,"chaveOperacao",java.util.UUID.randomUUID().toString())))).andExpect(status().isNotFound());
        mvc.perform(patch("/api/v1/workspace/ordens/"+ids.get("order")+"/status").header("Authorization",token(admin)).contentType("application/json").content("{\"status\":\"CONCLUIDO\"}")).andExpect(status().isConflict());
        mvc.perform(patch("/api/v1/workspace/ordens/"+ids.get("order")+"/status").header("Authorization",token(admin)).contentType("application/json").content("{\"status\":\"CANCELADO\"}")).andExpect(status().isOk());
        mvc.perform(post("/api/v1/workspace/movimentacoes").header("Authorization",token(admin)).contentType("application/json").content(json.writeValueAsString(Map.of("itemEstoqueId",ids.get("item"),"tipoMovimentacao","CONSUMO_OS","quantidade",1,"ordemServicoId",ids.get("order"),"chaveOperacao",java.util.UUID.randomUUID().toString())))).andExpect(status().isConflict());
        org.junit.jupiter.api.Assertions.assertEquals(0,em.find(ItemEstoqueEntity.class,ids.get("item")).getQuantidadeAtual().compareTo(BigDecimal.TEN));
    }
    @Test void passwordChangesRevokeExistingSessions() throws Exception {
        String old=token(admin);
        mvc.perform(put("/api/v1/workspace/minha-senha").header("Authorization",old).contentType("application/json").content("{\"senhaAtual\":\"SenhaDeTeste@12345\",\"novaSenha\":\"SenhaNovaDeTeste@12345\"}")).andExpect(status().isNoContent());
        mvc.perform(get("/api/v1/workspace/sessao").header("Authorization",old)).andExpect(status().isUnauthorized());
        mvc.perform(post("/api/v1/auth/login").contentType("application/json").content(json.writeValueAsString(Map.of("email",admin.getEmail(),"senha","SenhaNovaDeTeste@12345")))).andExpect(status().isOk());
    }
    @Test void administratorDeactivationRevokesTokensAndCannotDisableHimself() throws Exception {
        String old=token(engineer);
        mvc.perform(patch("/api/v1/workspace/usuarios/"+engineer.getId()).header("Authorization",token(admin)).contentType("application/json").content(json.writeValueAsString(Map.of("nome",engineer.getNome(),"email",engineer.getEmail(),"perfil","ENGENHEIRO","ativo",false)))).andExpect(status().isOk());
        mvc.perform(get("/api/v1/workspace/sessao").header("Authorization",old)).andExpect(status().isUnauthorized());
        mvc.perform(patch("/api/v1/workspace/usuarios/"+admin.getId()).header("Authorization",token(admin)).contentType("application/json").content(json.writeValueAsString(Map.of("nome",admin.getNome(),"email",admin.getEmail(),"perfil","SUPER_ADMIN","ativo",false)))).andExpect(status().isConflict());
    }
    @Test void changingUserEmailRevokesGoogleLinkAndDoesNotExposeCredentials() throws Exception {
        engineer.setGoogleSubject("google-subject-before-email-change");
        engineer.setGoogleLoginAutorizado(true);
        em.flush();
        String oldToken=token(engineer);
        String changedEmail="engineer-updated@test.invalid";

        mvc.perform(patch("/api/v1/workspace/usuarios/"+engineer.getId()).header("Authorization",token(admin))
                .contentType("application/json").content(json.writeValueAsString(Map.of(
                    "nome",engineer.getNome(),"email",changedEmail,"perfil","ENGENHEIRO","ativo",true))))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.email").value(changedEmail))
            .andExpect(jsonPath("$.googleLoginAutorizado").value(false))
            .andExpect(jsonPath("$.senhaHash").doesNotExist())
            .andExpect(jsonPath("$.googleSubject").doesNotExist());

        em.flush();
        em.clear();
        var persisted=em.find(UsuarioEntity.class,engineer.getId());
        Assertions.assertNull(persisted.getGoogleSubject());
        Assertions.assertFalse(persisted.isGoogleLoginAutorizado());
        mvc.perform(get("/api/v1/workspace/sessao").header("Authorization",oldToken)).andExpect(status().isUnauthorized());
    }
    @Test void documentsAreStoredVersionedAndScoped() throws Exception {
        Long projectId=em.createQuery("select p.id from ProjetoObraEntity p where p.empresaId=:tenant",Long.class).setParameter("tenant",admin.getEmpresaId()).getSingleResult();
        var file=new org.springframework.mock.web.MockMultipartFile("arquivo","teste.pdf","application/pdf","%PDF-test".getBytes(java.nio.charset.StandardCharsets.UTF_8));
        var result=mvc.perform(multipart("/api/v1/workspace/documentos").file(file).param("projetoObraId",projectId.toString()).param("titulo","Documento teste").param("tipoDocumento","PDF").header("Authorization",token(admin))).andExpect(status().isCreated()).andReturn();
        Long id=json.readTree(result.getResponse().getContentAsString()).get("id").asLong();
        mvc.perform(get("/api/v1/workspace/documentos/"+id+"/arquivo").header("Authorization",token(admin))).andExpect(status().isOk()).andExpect(content().bytes("%PDF-test".getBytes(java.nio.charset.StandardCharsets.UTF_8)));
        mvc.perform(get("/api/v1/workspace/documentos/"+id+"/arquivo").header("Authorization",token(outsider))).andExpect(status().isNotFound());
        mvc.perform(multipart("/api/v1/workspace/documentos").file(file).param("projetoObraId",projectId.toString()).param("titulo","Documento teste").param("tipoDocumento","PDF").param("documentoAnteriorId",id.toString()).header("Authorization",token(admin))).andExpect(status().isCreated()).andExpect(jsonPath("$.versao").value(2));
    }
    @Test void generalDocumentArchivePreservesConfirmationAndCompanyScope() throws Exception {
        var file = new org.springframework.mock.web.MockMultipartFile("arquivo", "memorial.pdf", "application/pdf", "%PDF-test".getBytes(java.nio.charset.StandardCharsets.UTF_8));
        var created = mvc.perform(multipart("/api/v1/workspace/documentos").file(file)
                .param("projetoObraId", ownProject().toString()).param("titulo", "Memorial de teste")
                .param("tipoDocumento", "PDF").header("Authorization", token(admin)))
            .andExpect(status().isCreated()).andReturn();
        Long id = json.readTree(created.getResponse().getContentAsString()).get("id").asLong();

        mvc.perform(post("/api/v1/workspace/documentos/" + id + "/arquivar")
                .header("Authorization", token(admin)).contentType("application/json")
                .content("{\"confirmacao\":\"Título incorreto\"}"))
            .andExpect(status().isConflict());
        mvc.perform(post("/api/v1/workspace/documentos/" + id + "/arquivar")
                .header("Authorization", token(outsider)).contentType("application/json")
                .content("{\"confirmacao\":\"Memorial de teste\"}"))
            .andExpect(status().isNotFound());
        mvc.perform(post("/api/v1/workspace/documentos/" + id + "/arquivar")
                .header("Authorization", token(admin)).contentType("application/json")
                .content("{\"confirmacao\":\"Memorial de teste\"}"))
            .andExpect(status().isNoContent());
        Assertions.assertTrue(em.find(DocumentoProjetoEntity.class, id).isArquivado());
    }

    @Test void additionalModulesPersistAndValidateUpdates() throws Exception {
        Long projectId=em.createQuery("select p.id from ProjetoObraEntity p where p.empresaId=:tenant",Long.class).setParameter("tenant",admin.getEmpresaId()).getSingleResult();
        Long stage=create("/cronograma",Map.of("projetoObraId",projectId,"nomeEtapa","Etapa teste","ordemExecucao",1,"dataInicioPrevista",LocalDate.now().toString(),"dataFimPrevista",LocalDate.now().plusDays(1).toString())).get("id").asLong();
        mvc.perform(patch("/api/v1/workspace/cronograma/"+stage+"/progresso").header("Authorization",token(admin)).contentType("application/json").content("{\"percentualExecutado\":50}")).andExpect(status().isOk()).andExpect(jsonPath("$.percentualExecutado").value(50));
        mvc.perform(patch("/api/v1/workspace/cronograma/"+stage+"/progresso").header("Authorization",token(admin)).contentType("application/json").content("{\"percentualExecutado\":101}")).andExpect(status().isBadRequest());
        Long quality=create("/qualidade",Map.of("projetoObraId",projectId,"responsavelId",engineer.getId(),"titulo","Ocorrência teste","normaRegulamentadora","Referência teste","grauSeveridade","BAIXA")).get("id").asLong();
        mvc.perform(patch("/api/v1/workspace/qualidade/"+quality+"/status").header("Authorization",token(admin)).contentType("application/json").content("{\"status\":\"RESOLVIDO\"}")).andExpect(status().isOk());
        Long unit=create("/unidades",Map.of("projetoObraId",projectId,"codigoUnidade","UN-TEST","areaPrivativaM2",50,"valorTabela",1000)).get("id").asLong();
        mvc.perform(patch("/api/v1/workspace/unidades/"+unit+"/status").header("Authorization",token(admin)).contentType("application/json").content("{\"status\":\"RESERVADO\",\"situacaoEsperada\":\"DISPONIVEL\"}")).andExpect(status().isOk());
        mvc.perform(patch("/api/v1/workspace/unidades/"+unit+"/status").header("Authorization",token(admin)).contentType("application/json").content("{\"status\":\"VENDIDO\",\"situacaoEsperada\":\"DISPONIVEL\"}")).andExpect(status().isConflict());
        var client=user(admin.getEmpresaId(),"warranty-basic@test.invalid","CLIENTE");
        create("/acessos",Map.of("usuarioId",client.getId(),"projetoObraId",projectId,"unidadeImobiliariaId",unit));
        create("/garantias",Map.of("unidadeImobiliariaId",unit,"usuarioClienteId",client.getId(),"categoriaDefeito","Teste","descricaoDefeito","Descrição de teste"));
    }

    @Test void invalidCredentialsNeverAuthenticate() throws Exception {
        mvc.perform(post("/api/v1/auth/login").contentType("application/json").content(json.writeValueAsString(Map.of("email",admin.getEmail(),"senha","errada"))))
            .andExpect(status().isUnauthorized()).andExpect(jsonPath("$.token").doesNotExist());
        mvc.perform(post("/api/v1/auth/login").contentType("application/json").content("{\"email\":\"missing@test.invalid\",\"senha\":\"errada\"}"))
            .andExpect(status().isUnauthorized());
    }
    @Test void validLoginReturnsSignedTokenWithoutPassword() throws Exception {
        mvc.perform(post("/api/v1/auth/login").contentType("application/json").content(json.writeValueAsString(Map.of("email",admin.getEmail(),"senha","SenhaDeTeste@12345"))))
            .andExpect(status().isOk()).andExpect(jsonPath("$.token", matchesPattern("[^.]+\\.[^.]+\\.[^.]+")))
            .andExpect(jsonPath("$.senhaHash").doesNotExist());
    }
    @Test void inactiveUsersCannotLoginOrReuseTokens() throws Exception {
        String oldToken = token(admin); admin.setAtivo(false); em.flush();
        mvc.perform(get("/api/v1/workspace/sessao").header("Authorization",oldToken)).andExpect(status().isUnauthorized());
        mvc.perform(post("/api/v1/auth/login").contentType("application/json").content(json.writeValueAsString(Map.of("email",admin.getEmail(),"senha","SenhaDeTeste@12345"))))
            .andExpect(status().isUnauthorized());
    }
    @Test void anonymousAndForgedTokensAreRejected() throws Exception {
        mvc.perform(get("/api/v1/workspace/registros/projetos")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/v1/workspace/registros/projetos").header("Authorization","Bearer mock-jwt-token-1" )).andExpect(status().isUnauthorized());
        mvc.perform(post("/api/v1/auth/cadastrar").contentType("application/json").content("{}")).andExpect(status().isUnauthorized());
    }
    @Test void companyScopeCannotBeOverriddenByClient() throws Exception {
        mvc.perform(get("/api/v1/workspace/registros/projetos").header("Authorization",token(admin)))
            .andExpect(status().isOk()).andExpect(jsonPath("$.total").value(1))
            .andExpect(jsonPath("$.items[0].nome").value("Obra da empresa A"));
        mvc.perform(get("/api/v1/workspace/registros/projetos").header("Authorization",token(admin)).header("X-Tenant-ID",outsider.getEmpresaId()))
            .andExpect(status().isForbidden());
    }
    @Test void allReadQueriesExecuteAgainstDatabase() throws Exception {
        for (String resource : new String[]{"estoque","documentos","cronograma","qualidade","equipes","unidades","contratos","cotacoes","auditoria","ordens","garantias"}) {
            mvc.perform(get("/api/v1/workspace/registros/" + resource).header("Authorization",token(admin)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.total").value(0));
        }
    }
    @Test void roleChecksAndPaginationAreEnforced() throws Exception {
        mvc.perform(get("/api/v1/workspace/registros/auditoria").header("Authorization",token(engineer))).andExpect(status().isForbidden());
        mvc.perform(get("/api/v1/workspace/registros/projetos?size=1000").header("Authorization",token(admin))).andExpect(status().isBadRequest());
        mvc.perform(get("/api/v1/projetos").header("Authorization",token(admin))).andExpect(status().isForbidden());
    }
    @Test void projectCreationValidatesOwnershipAndPersistsAudit() throws Exception {
        var payload = new java.util.HashMap<String,Object>(Map.of("nome","Nova obra real","engenheiroResponsavelId",outsider.getId(),"vgvEstimado",100,"areaTotalM2",50,"dataInicio",LocalDate.now(),"dataPrevisaoFim",LocalDate.now().plusDays(30)));
        mvc.perform(post("/api/v1/workspace/projetos").header("Authorization",token(admin)).contentType("application/json").content(json.writeValueAsString(payload)))
            .andExpect(status().isBadRequest());
        payload.put("engenheiroResponsavelId",engineer.getId());
        mvc.perform(post("/api/v1/workspace/projetos").header("Authorization",token(admin)).contentType("application/json").content(json.writeValueAsString(payload)))
            .andExpect(status().isCreated()).andExpect(jsonPath("$.empresaId").value(admin.getEmpresaId()));
        em.persist(LogAuditoriaEntity.builder().empresaId(outsider.getEmpresaId()).usuarioId(outsider.getId())
            .acao("CRIAR_PROJETO").entidadeAfetada("projeto_obra").build());
        mvc.perform(get("/api/v1/workspace/registros/auditoria").header("Authorization",token(admin)))
            .andExpect(jsonPath("$.total").value(1))
            .andExpect(jsonPath("$.items[0].acao").value("CRIAR_PROJETO"));
        mvc.perform(get("/api/v1/workspace/registros/auditoria")
                .param("usuarioId", admin.getId().toString()).param("acao", "CRIAR_PROJETO")
                .param("inicio", "2000-01-01T00:00:00.000Z")
                .header("Authorization",token(admin)))
            .andExpect(status().isOk()).andExpect(jsonPath("$.total").value(1))
            .andExpect(jsonPath("$.items[0].usuarioNome").value(admin.getNome()));
        mvc.perform(get("/api/v1/workspace/registros/auditoria")
                .param("usuarioId", outsider.getId().toString()).header("Authorization",token(admin)))
            .andExpect(status().isOk()).andExpect(jsonPath("$.total").value(0));
        mvc.perform(get("/api/v1/workspace/registros/auditoria")
                .param("fim", "2000-01-01T00:00:00.000Z").header("Authorization",token(admin)))
            .andExpect(status().isOk()).andExpect(jsonPath("$.total").value(0));
    }
    @Test void invalidDatesAndMissingFieldsReturnBadRequest() throws Exception {
        mvc.perform(post("/api/v1/auth/login").contentType("application/json").content("{}" )).andExpect(status().isBadRequest());
        var payload = Map.of("nome","Obra","engenheiroResponsavelId",engineer.getId(),"vgvEstimado",100,"areaTotalM2",50,"dataInicio","2026-12-31","dataPrevisaoFim","2026-01-01");
        mvc.perform(post("/api/v1/workspace/projetos").header("Authorization",token(admin)).contentType("application/json").content(json.writeValueAsString(payload))).andExpect(status().isBadRequest());
    }
    @Test void installationCreatesOnlySuppliedDataAndCannotBeRepeated() throws Exception {
        em.createQuery("delete from ProjetoObraEntity").executeUpdate();
        em.createQuery("delete from UsuarioEntity").executeUpdate();
        em.createQuery("delete from EmpresaEntity").executeUpdate();
        em.clear();
        mvc.perform(get("/api/v1/instalacao")).andExpect(status().isOk()).andExpect(jsonPath("$.necessaria").value(true));
        String payload = json.writeValueAsString(Map.of("nomeFantasia","Empresa informada","razaoSocial","Razão informada LTDA","cnpj","12345678000190","nome","Administrador informado","email","novo@test.invalid","senha","SenhaDeTeste@12345"));
        mvc.perform(post("/api/v1/instalacao").contentType("application/json").content(payload)).andExpect(status().isCreated());
        mvc.perform(get("/api/v1/instalacao")).andExpect(jsonPath("$.necessaria").value(false));
        mvc.perform(post("/api/v1/instalacao").contentType("application/json").content(payload)).andExpect(status().isConflict());
        mvc.perform(post("/api/v1/auth/login").contentType("application/json").content("{\"email\":\"novo@test.invalid\",\"senha\":\"SenhaDeTeste@12345\"}"))
            .andExpect(status().isOk()).andExpect(jsonPath("$.nome").value("Administrador informado"));
    }
    @Test void administratorsRegisterUsersOnlyInTheirCompanyAndNeverReturnHashes() throws Exception {
        String payload = json.writeValueAsString(Map.of("empresaId",outsider.getEmpresaId(),"nome","Novo engenheiro","email","new@test.invalid","senhaHash","SenhaDeTeste@12345","perfil","ENGENHEIRO","ativo",true));
        mvc.perform(post("/api/v1/auth/cadastrar").header("Authorization",token(engineer)).contentType("application/json").content(payload))
            .andExpect(status().isForbidden());
        mvc.perform(post("/api/v1/auth/cadastrar").header("Authorization",token(admin)).contentType("application/json").content(payload))
            .andExpect(status().isCreated()).andExpect(jsonPath("$.senhaHash").doesNotExist());
        var registered=em.createQuery("from UsuarioEntity u where u.email='new@test.invalid'", UsuarioEntity.class).getSingleResult();
        Assertions.assertEquals(admin.getEmpresaId(), registered.getEmpresaId());
        Assertions.assertNull(registered.getGoogleSubject());
        mvc.perform(get("/api/v1/workspace/registros/usuarios").header("Authorization",token(admin)))
            .andExpect(status().isOk()).andExpect(jsonPath("$.items[*].senhaHash").doesNotExist());
    }

    private com.fasterxml.jackson.databind.JsonNode rh(String resource,Object body) throws Exception {
        return json.readTree(mvc.perform(post("/api/v1/workspace/rh/"+resource).header("Authorization",token(admin)).contentType("application/json").content(json.writeValueAsString(body))).andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
    }
    private Map<String,Object> hrEmployeeBody(Long department,Long job) {
        return new java.util.HashMap<>(Map.of("matricula","RH-001","nome","Pessoa de teste","cpf","52998224725","email","pessoa.rh@test.invalid","admissao",LocalDate.now().minusYears(1).toString(),"vinculo","CLT","departamentoId",department,"cargoId",job,"salarioBase",3000,"jornadaSemanalMinutos",2640));
    }
    private Long hrEmployee() throws Exception {
        Long dep=rh("estrutura",Map.of("tipo","DEPARTAMENTO","nome","Departamento teste","ativo",true)).get("id").asLong();
        Long job=rh("estrutura",Map.of("tipo","CARGO","nome","Cargo teste","departamentoId",dep,"ativo",true)).get("id").asLong();
        return rh("funcionarios",hrEmployeeBody(dep,job)).get("id").asLong();
    }
    @Test void hrCreatesHashedLoginOnceAndRequiresFirstPasswordChange() throws Exception {
        Long dep=rh("estrutura",Map.of("tipo","DEPARTAMENTO","nome","Operação","ativo",true)).get("id").asLong();
        Long job=rh("estrutura",Map.of("tipo","CARGO","nome","Pedreiro","departamentoId",dep,"ativo",true)).get("id").asLong();
        var body=hrEmployeeBody(dep,job);var response=rh("funcionarios",body);
        String initial=response.get("acessoInicial").get("senha").asText();Long userId=response.get("usuarioId").asLong();
        var user=em.find(UsuarioEntity.class,userId);String hash=user.getSenhaHash();
        org.junit.jupiter.api.Assertions.assertTrue(encoder.matches(initial,hash));
        org.junit.jupiter.api.Assertions.assertNotEquals(initial,hash);
        org.junit.jupiter.api.Assertions.assertEquals("COLABORADOR",user.getPerfil());
        org.junit.jupiter.api.Assertions.assertTrue(user.isExigeTrocaSenha());
        String loginBody=json.writeValueAsString(Map.of("email",user.getEmail(),"senha",initial,"perfil","COLABORADOR"));
        var login=mvc.perform(post("/api/v1/auth/login").contentType("application/json").content(loginBody)).andExpect(status().isOk()).andReturn();
        String auth="Bearer "+json.readTree(login.getResponse().getContentAsString()).get("token").asText();
        mvc.perform(get("/api/v1/workspace/sessao").header("Authorization",auth)).andExpect(status().isOk()).andExpect(jsonPath("$.exigeTrocaSenha").value(true));
        mvc.perform(get("/api/v1/workspace/colaborador").header("Authorization",auth)).andExpect(status().isForbidden()).andExpect(jsonPath("$.code").value("PASSWORD_CHANGE_REQUIRED"));
        mvc.perform(put("/api/v1/workspace/minha-senha").header("Authorization",auth).contentType("application/json").content(json.writeValueAsString(Map.of("senhaAtual",initial,"novaSenha",initial)))).andExpect(status().isBadRequest());
        mvc.perform(put("/api/v1/workspace/minha-senha").header("Authorization",auth).contentType("application/json").content(json.writeValueAsString(Map.of("senhaAtual",initial,"novaSenha","NovaSenhaColaborador@12345")))).andExpect(status().isNoContent());
        mvc.perform(get("/api/v1/workspace/sessao").header("Authorization",auth)).andExpect(status().isUnauthorized());
        mvc.perform(post("/api/v1/auth/login").contentType("application/json").content(loginBody)).andExpect(status().isUnauthorized());
        var fresh=mvc.perform(post("/api/v1/auth/login").contentType("application/json").content(json.writeValueAsString(Map.of("email",user.getEmail(),"senha","NovaSenhaColaborador@12345")))).andExpect(status().isOk()).andReturn();
        String newAuth="Bearer "+json.readTree(fresh.getResponse().getContentAsString()).get("token").asText();
        mvc.perform(get("/api/v1/workspace/colaborador").header("Authorization",newAuth)).andExpect(status().isOk()).andExpect(jsonPath("$.cargo").value("Pedreiro")).andExpect(jsonPath("$.cpf").doesNotExist());
        mvc.perform(get("/api/v1/workspace/rh/registros/funcionarios").header("Authorization",newAuth)).andExpect(status().isForbidden());
        mvc.perform(put("/api/v1/workspace/rh/funcionarios/"+response.get("id").asLong()+"?versao=0").header("Authorization",token(admin)).contentType("application/json").content(json.writeValueAsString(body))).andExpect(status().isOk()).andExpect(jsonPath("$.acessoInicial").doesNotExist());
        mvc.perform(get("/api/v1/workspace/rh/registros/funcionarios/"+response.get("id").asLong()).header("Authorization",token(admin))).andExpect(jsonPath("$.acessoInicial").doesNotExist());
        org.junit.jupiter.api.Assertions.assertFalse(em.find(UsuarioEntity.class,userId).isExigeTrocaSenha());
    }
    @Test void hrAccessRespectsEmailUniquenessLimitsAndExistingAccountPasswords() throws Exception {
        Long id=hrEmployee();var employee=em.find(RhFuncionarioEntity.class,id);var body=hrEmployeeBody(employee.getDepartamentoId(),employee.getCargoId());
        var linked=em.find(UsuarioEntity.class,employee.getUsuarioId());String hash=linked.getSenhaHash();
        var hr=user(admin.getEmpresaId(),"access-hr@test.invalid","RH");
        body.put("usuarioId",engineer.getId());
        mvc.perform(put("/api/v1/workspace/rh/funcionarios/"+id+"?versao=0").header("Authorization",token(hr)).contentType("application/json").content(json.writeValueAsString(body))).andExpect(status().isForbidden());
        body.remove("usuarioId");body.put("matricula","RH-002");body.put("cpf","11144477735");
        mvc.perform(post("/api/v1/workspace/rh/funcionarios").header("Authorization",token(hr)).contentType("application/json").content(json.writeValueAsString(body))).andExpect(status().isConflict());
        org.junit.jupiter.api.Assertions.assertEquals(hash,linked.getSenhaHash());
        body.remove("email");
        mvc.perform(post("/api/v1/workspace/rh/funcionarios").header("Authorization",token(hr)).contentType("application/json").content(json.writeValueAsString(body))).andExpect(status().isBadRequest());
        body.put("email","another-staff@test.invalid");
        var license=new LicencaEmpresaEntity();license.setEmpresaId(admin.getEmpresaId());license.setLimiteUsuarios(4);em.persist(license);em.flush();
        mvc.perform(post("/api/v1/workspace/rh/funcionarios").header("Authorization",token(hr)).contentType("application/json").content(json.writeValueAsString(body))).andExpect(status().isConflict());
        org.junit.jupiter.api.Assertions.assertEquals(1L,em.createQuery("select count(f) from RhFuncionarioEntity f where f.empresaId=:t",Long.class).setParameter("t",admin.getEmpresaId()).getSingleResult());
    }
    @Test void hrCanLinkExistingAccountWithoutReissuingCredentialsAndCannotEscalateRoles() throws Exception {
        Long dep=rh("estrutura",Map.of("tipo","DEPARTAMENTO","nome","Gestão","ativo",true)).get("id").asLong();
        Long job=rh("estrutura",Map.of("tipo","CARGO","nome","Diretor","departamentoId",dep,"ativo",true)).get("id").asLong();
        var body=hrEmployeeBody(dep,job);body.put("usuarioId",engineer.getId());String original=engineer.getSenhaHash();
        rh("funcionarios",body);
        org.junit.jupiter.api.Assertions.assertEquals(original,engineer.getSenhaHash());
        body.put("usuarioId",outsider.getId());body.put("cpf","11144477735");body.put("matricula","RH-002");
        mvc.perform(post("/api/v1/workspace/rh/funcionarios").header("Authorization",token(admin)).contentType("application/json").content(json.writeValueAsString(body))).andExpect(status().isNotFound());
        body.remove("usuarioId");body.put("email","director@test.invalid");body.put("perfil","SUPER_ADMIN");
        var hr=user(admin.getEmpresaId(),"director-hr@test.invalid","RH");
        var result=mvc.perform(post("/api/v1/workspace/rh/funcionarios").header("Authorization",token(hr)).contentType("application/json").content(json.writeValueAsString(body))).andExpect(status().isOk()).andExpect(jsonPath("$.acessoInicial.perfil").value("COLABORADOR")).andReturn();
        org.junit.jupiter.api.Assertions.assertFalse(json.readTree(result.getResponse().getContentAsString()).has("senhaHash"));
    }
    @Test void terminatingEmployeeDisablesLoginAndRevokesSessions() throws Exception {
        Long id=hrEmployee();var f=em.find(RhFuncionarioEntity.class,id);var user=em.find(UsuarioEntity.class,f.getUsuarioId());user.setExigeTrocaSenha(false);em.flush();
        String old=token(user);
        mvc.perform(get("/api/v1/workspace/colaborador").header("Authorization",old)).andExpect(status().isOk());
        mvc.perform(post("/api/v1/workspace/rh/funcionarios/"+id+"/desligar").header("Authorization",token(admin)).contentType("application/json").content(json.writeValueAsString(Map.of("data",LocalDate.now().toString(),"versao",f.getVersao())))).andExpect(status().isOk());
        mvc.perform(get("/api/v1/workspace/colaborador").header("Authorization",old)).andExpect(status().isUnauthorized());
        org.junit.jupiter.api.Assertions.assertFalse(user.getAtivo());
    }
    @Test void employeePortalOnlyReturnsOwnReleasedPayrollAndAttendance() throws Exception {
        Long id=hrEmployee();var first=em.find(RhFuncionarioEntity.class,id);
        var body=hrEmployeeBody(first.getDepartamentoId(),first.getCargoId());body.put("matricula","RH-002");body.put("cpf","11144477735");body.put("email","second-employee@test.invalid");
        Long second=rh("funcionarios",body).get("id").asLong();
        var user=em.find(UsuarioEntity.class,first.getUsuarioId());user.setExigeTrocaSenha(false);em.flush();String auth=token(user);
        rh("ponto",Map.of("funcionarioId",id,"data",LocalDate.now().toString(),"entrada","08:00","saida","17:00"));
        rh("ponto",Map.of("funcionarioId",second,"data",LocalDate.now().toString(),"entrada","07:00","saida","16:00"));
        Long sheet=rh("folhas",Map.of("competencia",java.time.YearMonth.now().toString())).get("id").asLong();
        rh("lancamentos",Map.of("folhaId",sheet,"funcionarioId",id,"codigo","SALARIO","descricao","Salário informado","natureza","PROVENTO","valor",3000));
        rh("lancamentos",Map.of("folhaId",sheet,"funcionarioId",second,"codigo","BONUS","descricao","Valor privado de outro funcionário","natureza","PROVENTO","valor",8000));
        mvc.perform(get("/api/v1/workspace/colaborador/folhas").header("Authorization",auth)).andExpect(jsonPath("$.length()").value(0));
        mvc.perform(get("/api/v1/workspace/colaborador/folhas/"+sheet).header("Authorization",auth)).andExpect(status().isNotFound());
        var h=em.find(RhFolhaEntity.class,sheet);
        mvc.perform(post("/api/v1/workspace/rh/folhas/"+sheet+"/fechar").header("Authorization",token(admin)).contentType("application/json").content(json.writeValueAsString(Map.of("versao",h.getVersao())))).andExpect(status().isOk());
        mvc.perform(get("/api/v1/workspace/colaborador/folhas/"+sheet).header("Authorization",auth)).andExpect(status().isOk()).andExpect(jsonPath("$.liquido").value(3000)).andExpect(jsonPath("$.lancamentos.length()").value(1));
        mvc.perform(get("/api/v1/workspace/colaborador/ponto?funcionarioId="+second).header("Authorization",auth)).andExpect(status().isOk()).andExpect(jsonPath("$.total").value(1)).andExpect(jsonPath("$.items[0].entrada").value("08:00:00"));
        mvc.perform(get("/api/v1/workspace/colaborador").header("Authorization",token(outsider))).andExpect(status().isNotFound());
    }
    @Test void hrRestrictsSensitiveDataAndMasksCpfInLists() throws Exception {
        Long id=hrEmployee();var hr=user(admin.getEmpresaId(),"hr@test.invalid","RH");var foreignHr=user(outsider.getEmpresaId(),"foreign-hr@test.invalid","RH");
        mvc.perform(get("/api/v1/workspace/rh/registros/funcionarios").header("Authorization",token(hr))).andExpect(status().isOk()).andExpect(jsonPath("$.items[0].cpf").value("***.***.247-**"));
        mvc.perform(get("/api/v1/workspace/rh/registros/funcionarios/"+id).header("Authorization",token(engineer))).andExpect(status().isForbidden());
        mvc.perform(get("/api/v1/workspace/rh/registros/funcionarios/"+id).header("Authorization",token(foreignHr))).andExpect(status().isNotFound());
        mvc.perform(get("/api/v1/workspace/rh/registros/funcionarios").header("Authorization",token(foreignHr))).andExpect(jsonPath("$.total").value(0));
        mvc.perform(get("/api/v1/workspace/registros/usuarios").header("Authorization",token(hr))).andExpect(status().isForbidden());
        mvc.perform(get("/api/v1/workspace/rh/registros/funcionarios?page=-1").header("Authorization",token(admin))).andExpect(status().isBadRequest());
    }
    @Test void hrValidatesCpfStructuresAndStaleEdits() throws Exception {
        Long id=hrEmployee();var employee=em.find(RhFuncionarioEntity.class,id);var body=hrEmployeeBody(employee.getDepartamentoId(),employee.getCargoId());body.put("cpf","00000000000");body.put("matricula","RH-002");
        mvc.perform(post("/api/v1/workspace/rh/funcionarios").header("Authorization",token(admin)).contentType("application/json").content(json.writeValueAsString(body))).andExpect(status().isBadRequest());
        body.put("cpf","52998224725");body.put("nome","Nome atualizado");
        mvc.perform(put("/api/v1/workspace/rh/funcionarios/"+id+"?versao=0").header("Authorization",token(admin)).contentType("application/json").content(json.writeValueAsString(body))).andExpect(status().isOk()).andExpect(jsonPath("$.versao").value(1));
        mvc.perform(put("/api/v1/workspace/rh/funcionarios/"+id+"?versao=0").header("Authorization",token(admin)).contentType("application/json").content(json.writeValueAsString(body))).andExpect(status().isConflict());
        mvc.perform(put("/api/v1/workspace/rh/estrutura/"+employee.getDepartamentoId()+"?versao=0").header("Authorization",token(admin)).contentType("application/json").content(json.writeValueAsString(Map.of("tipo","DEPARTAMENTO","nome","Departamento teste","ativo",false)))).andExpect(status().isConflict());
    }
    @Test void hrAttendanceComputesActualIntervalAndLocksApprovedRecord() throws Exception {
        Long id=hrEmployee();var request=Map.of("funcionarioId",id,"data",LocalDate.now().toString(),"entrada","08:00","saidaIntervalo","12:00","retornoIntervalo","13:00","saida","17:00");
        var point=rh("ponto",request);org.junit.jupiter.api.Assertions.assertEquals(480,point.get("minutosTrabalhados").asInt());
        mvc.perform(post("/api/v1/workspace/rh/ponto/"+point.get("id").asLong()+"/aprovar").header("Authorization",token(admin)).contentType("application/json").content("{\"versao\":0}")).andExpect(status().isOk());em.flush();
        mvc.perform(put("/api/v1/workspace/rh/ponto/"+point.get("id").asLong()+"?versao=1").header("Authorization",token(admin)).contentType("application/json").content(json.writeValueAsString(request))).andExpect(status().isConflict());
        var invalid=new java.util.HashMap<String,Object>(request);invalid.put("retornoIntervalo","11:00");
        mvc.perform(post("/api/v1/workspace/rh/ponto").header("Authorization",token(admin)).contentType("application/json").content(json.writeValueAsString(invalid))).andExpect(status().isBadRequest());
    }
    @Test void hrRejectsOverlappingApprovedAbsencesAndTerminatedAdmissions() throws Exception {
        Long id=hrEmployee();String start=LocalDate.now().plusDays(1).toString(),end=LocalDate.now().plusDays(10).toString();
        Long first=rh("afastamentos",Map.of("funcionarioId",id,"tipo","FERIAS","inicio",start,"fim",end)).get("id").asLong();
        Long second=rh("afastamentos",Map.of("funcionarioId",id,"tipo","LICENCA","inicio",start,"fim",end)).get("id").asLong();
        mvc.perform(post("/api/v1/workspace/rh/afastamentos/"+first+"/decisao").header("Authorization",token(admin)).contentType("application/json").content("{\"situacao\":\"APROVADO\",\"versao\":0}")).andExpect(status().isOk());em.flush();
        mvc.perform(post("/api/v1/workspace/rh/afastamentos/"+second+"/decisao").header("Authorization",token(admin)).contentType("application/json").content("{\"situacao\":\"APROVADO\",\"versao\":0}")).andExpect(status().isConflict());
        mvc.perform(post("/api/v1/workspace/rh/funcionarios/"+id+"/desligar").header("Authorization",token(admin)).contentType("application/json").content(json.writeValueAsString(Map.of("data",LocalDate.now().toString(),"versao",0)))).andExpect(status().isOk());em.flush();
        mvc.perform(post("/api/v1/workspace/rh/afastamentos").header("Authorization",token(admin)).contentType("application/json").content(json.writeValueAsString(Map.of("funcionarioId",id,"tipo","FERIAS","inicio",start,"fim",end)))).andExpect(status().isConflict());
    }
    @Test void hrPayrollUsesManualValuesAndSealsClosedStatements() throws Exception {
        Long id=hrEmployee(),payroll=rh("folhas",Map.of("competencia",java.time.YearMonth.now().toString())).get("id").asLong();
        rh("lancamentos",Map.of("folhaId",payroll,"funcionarioId",id,"codigo","SALARIO","descricao","Valor conferido","natureza","PROVENTO","valor",3000));
        rh("lancamentos",Map.of("folhaId",payroll,"funcionarioId",id,"codigo","DESCONTO","descricao","Valor conferido","natureza","DESCONTO","valor",100));em.flush();
        var sheet=em.find(RhFolhaEntity.class,payroll);
        mvc.perform(post("/api/v1/workspace/rh/folhas/"+payroll+"/fechar").header("Authorization",token(admin)).contentType("application/json").content(json.writeValueAsString(Map.of("versao",sheet.getVersao())))).andExpect(status().isOk());em.flush();
        mvc.perform(get("/api/v1/workspace/rh/folhas/"+payroll+"/demonstrativo/"+id).header("Authorization",token(admin))).andExpect(status().isOk()).andExpect(jsonPath("$.liquido").value(2900));
        mvc.perform(post("/api/v1/workspace/rh/lancamentos").header("Authorization",token(admin)).contentType("application/json").content(json.writeValueAsString(Map.of("folhaId",payroll,"funcionarioId",id,"codigo","OUTRO","descricao","Outro","natureza","PROVENTO","valor",10)))).andExpect(status().isConflict());
        mvc.perform(post("/api/v1/workspace/rh/folhas/"+payroll+"/pagar").header("Authorization",token(admin)).contentType("application/json").content(json.writeValueAsString(Map.of("versao",sheet.getVersao(),"data",LocalDate.now().toString())))).andExpect(status().isOk());
    }
    @Test void hrTracksBenefitsTrainingAndCandidateRemoval() throws Exception {
        Long id=hrEmployee();rh("beneficios",Map.of("funcionarioId",id,"nome","Transporte","valorEmpresa",200,"descontoFuncionario",20,"inicio",LocalDate.now().toString(),"ativo",true));
        rh("treinamentos",Map.of("funcionarioId",id,"tipo","TREINAMENTO","titulo","Capacitação teste","realizacao",LocalDate.now().toString(),"validade",LocalDate.now().plusDays(10).toString(),"cargaHorariaMinutos",120));
        var person=em.find(RhFuncionarioEntity.class,id);Long vacancy=rh("vagas",Map.of("titulo","Vaga teste","departamentoId",person.getDepartamentoId(),"cargoId",person.getCargoId(),"quantidade",1,"descricao","Requisitos teste","abertura",LocalDate.now().toString(),"situacao","ABERTA")).get("id").asLong();
        Long candidate=rh("candidatos",Map.of("vagaId",vacancy,"nome","Candidato teste","email","candidate@test.invalid","etapa","INSCRITO")).get("id").asLong();
        mvc.perform(post("/api/v1/workspace/rh/candidatos/"+candidate+"/arquivar?versao=0").header("Authorization",token(admin))).andExpect(status().isNoContent());
        mvc.perform(get("/api/v1/workspace/rh/resumo").header("Authorization",token(admin))).andExpect(status().isOk()).andExpect(jsonPath("$.funcionariosAtivos").value(1)).andExpect(jsonPath("$.validadesAte30Dias").value(1));
        mvc.perform(get("/api/v1/workspace/rh/registros/candidatos").header("Authorization",token(admin))).andExpect(jsonPath("$.total").value(0));
    }

    @Autowired br.com.obra360.application.port.out.ArquivoPrivadoPort documentStorage;
    @Test void hrHistoryPreservesSalaryValuesReasonAndActorWithoutPersonalIdentifiers() throws Exception {
        Long id=hrEmployee();var employee=em.find(RhFuncionarioEntity.class,id);var body=hrEmployeeBody(employee.getDepartamentoId(),employee.getCargoId());body.put("salarioBase",3500);body.put("motivoAlteracao","Revisão contratual aprovada");
        mvc.perform(put("/api/v1/workspace/rh/funcionarios/"+id+"?versao=0").header("Authorization",token(admin)).contentType("application/json").content(json.writeValueAsString(body))).andExpect(status().isOk());em.flush();
        mvc.perform(get("/api/v1/workspace/rh/historico?funcionarioId="+id).header("Authorization",token(admin))).andExpect(status().isOk()).andExpect(jsonPath("$.total").value(2)).andExpect(jsonPath("$.items[0].anterior.salarioBase").value("3000.00")).andExpect(jsonPath("$.items[0].atual.salarioBase").value("3500.00")).andExpect(jsonPath("$.items[0].motivo").value("Revisão contratual aprovada")).andExpect(jsonPath("$.items[0].usuarioId").value(admin.getId())).andExpect(jsonPath("$.items[0].atual.cpf").doesNotExist()).andExpect(jsonPath("$.items[0].atual.email").doesNotExist());
        mvc.perform(get("/api/v1/workspace/rh/historico?funcionarioId="+id).header("Authorization",token(engineer))).andExpect(status().isForbidden());
        var outsideHr=user(outsider.getEmpresaId(),"dossier-other@test.invalid","RH");mvc.perform(get("/api/v1/workspace/rh/historico?funcionarioId="+id).header("Authorization",token(outsideHr))).andExpect(status().isNotFound());
    }
    @Test void hrSalaryChangeRequiresReason() throws Exception {
        Long id=hrEmployee();var employee=em.find(RhFuncionarioEntity.class,id);var body=hrEmployeeBody(employee.getDepartamentoId(),employee.getCargoId());body.put("salarioBase",3500);
        mvc.perform(put("/api/v1/workspace/rh/funcionarios/"+id+"?versao=0").header("Authorization",token(admin)).contentType("application/json").content(json.writeValueAsString(body))).andExpect(status().isBadRequest());
    }
    @Test void hrExistingStaffStartsWithObservedBaselineInsteadOfInventedAdmissionHistory() throws Exception {
        Long id=hrEmployee();em.createQuery("delete from RhHistoricoEntity h where h.funcionarioId=:id").setParameter("id",id).executeUpdate();
        var employee=em.find(RhFuncionarioEntity.class,id);var body=hrEmployeeBody(employee.getDepartamentoId(),employee.getCargoId());body.put("jornadaSemanalMinutos",2400);body.put("motivoAlteracao","Ajuste de jornada aprovado");
        mvc.perform(put("/api/v1/workspace/rh/funcionarios/"+id+"?versao=0").header("Authorization",token(admin)).contentType("application/json").content(json.writeValueAsString(body))).andExpect(status().isOk());em.flush();
        mvc.perform(get("/api/v1/workspace/rh/historico?funcionarioId="+id).header("Authorization",token(admin))).andExpect(jsonPath("$.total").value(2)).andExpect(jsonPath("$.items[1].tipo").value("BASE_INICIAL")).andExpect(jsonPath("$.items[1].dataReferencia").value(LocalDate.now().toString())).andExpect(jsonPath("$.items[1].atual.jornadaSemanalMinutos").value(2640));
    }
    private com.fasterxml.jackson.databind.JsonNode privateFile(Long employee,Long previous,byte[] bytes) throws Exception {
        var request=multipart("/api/v1/workspace/rh/documentos").file(new org.springframework.mock.web.MockMultipartFile("arquivo","contrato.pdf","application/pdf",bytes)).param("funcionarioId",employee.toString()).param("titulo","Contrato privado").param("categoria","CONTRATO");
        if(previous!=null)request.param("documentoAnteriorId",previous.toString());
        return json.readTree(mvc.perform(request.header("Authorization",token(admin))).andExpect(status().isCreated()).andExpect(jsonPath("$.referenciaArquivo").doesNotExist()).andReturn().getResponse().getContentAsString());
    }
    @Test void hrPrivateFilesKeepVersionsAndDenyOperationalAndOtherCompanyAccess() throws Exception {
        Long employee=hrEmployee();byte[] first="%PDF-1.7\nContrato original".getBytes(java.nio.charset.StandardCharsets.UTF_8),second="%PDF-1.7\nAditivo".getBytes(java.nio.charset.StandardCharsets.UTF_8);
        var doc1=privateFile(employee,null,first);Long id=doc1.get("id").asLong();var doc2=privateFile(employee,id,second);org.junit.jupiter.api.Assertions.assertEquals(2,doc2.get("numeroVersao").asInt());
        mvc.perform(get("/api/v1/workspace/rh/documentos/"+id+"/arquivo").header("Authorization",token(admin))).andExpect(status().isOk()).andExpect(header().string("Cache-Control","no-store")).andExpect(content().bytes(first));
        mvc.perform(get("/api/v1/workspace/rh/documentos/"+doc2.get("id").asLong()+"/arquivo").header("Authorization",token(admin))).andExpect(content().bytes(second));
        mvc.perform(get("/api/v1/workspace/rh/documentos/"+id+"/arquivo").header("Authorization",token(engineer))).andExpect(status().isForbidden());
        var other=user(outsider.getEmpresaId(),"private-other@test.invalid","RH");mvc.perform(get("/api/v1/workspace/rh/documentos/"+id+"/arquivo").header("Authorization",token(other))).andExpect(status().isNotFound());
        mvc.perform(get("/api/v1/workspace/rh/documentos").header("Authorization",token(other))).andExpect(jsonPath("$.total").value(0));
        mvc.perform(patch("/api/v1/workspace/rh/documentos/"+id+"/arquivo-status").header("Authorization",token(admin)).contentType("application/json").content("{\"arquivado\":true,\"versao\":0}")).andExpect(status().isOk()).andExpect(jsonPath("$.versao").value(1));
        mvc.perform(get("/api/v1/workspace/rh/documentos?funcionarioId="+employee).header("Authorization",token(admin))).andExpect(jsonPath("$.total").value(1));
        mvc.perform(get("/api/v1/workspace/rh/documentos?incluirArquivados=true&funcionarioId="+employee).header("Authorization",token(admin))).andExpect(jsonPath("$.total").value(2));
        mvc.perform(patch("/api/v1/workspace/rh/documentos/"+id+"/arquivo-status").header("Authorization",token(admin)).contentType("application/json").content("{\"arquivado\":false,\"versao\":0}")).andExpect(status().isConflict());
    }
    @Test void hrPrivateFilesRejectMismatchedContentAndDetectTampering() throws Exception {
        Long employee=hrEmployee();
        mvc.perform(multipart("/api/v1/workspace/rh/documentos").file(new org.springframework.mock.web.MockMultipartFile("arquivo","wrong.pdf","application/pdf","not pdf".getBytes())).param("funcionarioId",employee.toString()).param("titulo","Inválido").param("categoria","CONTRATO").header("Authorization",token(admin))).andExpect(status().isBadRequest());
        Long id=privateFile(employee,null,"%PDF-1.7\nOriginal".getBytes()).get("id").asLong();var doc=em.find(RhDocumentoEntity.class,id);
        String key=doc.getReferenciaArquivo();org.junit.jupiter.api.Assertions.assertTrue(key.startsWith("rh:"));
        java.nio.file.Files.write(((java.nio.file.Path)org.springframework.test.util.ReflectionTestUtils.getField(documentStorage,"root")).resolve("rh").resolve(key.substring(3)),"Corrompido".getBytes());
        mvc.perform(get("/api/v1/workspace/rh/documentos/"+id+"/arquivo").header("Authorization",token(admin))).andExpect(status().isConflict());
        org.junit.jupiter.api.Assertions.assertThrows(IllegalArgumentException.class,()->documentStorage.read(key));
    }

    private Long ownProject(){return em.createQuery("select p.id from ProjetoObraEntity p where p.empresaId=:t",Long.class).setParameter("t",admin.getEmpresaId()).getSingleResult();}
    private Map<String,Object> modelElement(String id,String type){
        return new java.util.LinkedHashMap<>(Map.ofEntries(Map.entry("id",id),Map.entry("pavimentoId","floor-1"),Map.entry("tipo",type),Map.entry("nome",type+" teste"),Map.entry("x",0),Map.entry("z",0),Map.entry("base",0),Map.entry("largura",5),Map.entry("profundidade",0.15),Map.entry("altura",2.8),Map.entry("rotacao",0),Map.entry("cor","#cbd5e1"),Map.entry("deslocamento",0)));
    }
    private Map<String,Object> modelDocument(java.util.List<Map<String,Object>> elements){return Map.of("schemaVersao",1,"pavimentos",java.util.List.of(Map.of("id","floor-1","nome","Térreo","cota",0,"altura",2.8)),"elementos",elements);}
    private com.fasterxml.jackson.databind.JsonNode modelSave(Long id,long version,Map<String,Object> document) throws Exception {
        return json.readTree(mvc.perform(put("/api/v1/workspace/modelador/modelos/"+id).header("Authorization",token(admin)).contentType("application/json").content(json.writeValueAsString(Map.of("versao",version,"nome","Modelo teste","motivo","Edição verificada","documento",document)))).andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
    }
    @Test void modelEditorPersistsDimensionsOpeningsAndRejectsStaleWrites() throws Exception {
        var created=create("/modelador/modelos",Map.of("projetoObraId",ownProject(),"nome","Modelo teste"));Long id=created.get("id").asLong();org.junit.jupiter.api.Assertions.assertEquals(0,created.get("documento").get("elementos").size());
        var wall=modelElement("wall-1","PAREDE");wall.put("rotacao",30);var door=modelElement("door-1","PORTA");door.put("paredeId","wall-1");door.put("largura",0.9);door.put("altura",2.1);
        var saved=modelSave(id,0,modelDocument(java.util.List.of(wall,door)));org.junit.jupiter.api.Assertions.assertEquals(2,saved.get("revisao").asInt());org.junit.jupiter.api.Assertions.assertEquals(1,saved.get("versao").asLong());
        mvc.perform(get("/api/v1/workspace/modelador/modelos/"+id).header("Authorization",token(admin))).andExpect(status().isOk()).andExpect(jsonPath("$.documento.elementos[0].rotacao").value(30)).andExpect(jsonPath("$.documento.elementos[1].paredeId").value("wall-1"));
        mvc.perform(put("/api/v1/workspace/modelador/modelos/"+id).header("Authorization",token(admin)).contentType("application/json").content(json.writeValueAsString(Map.of("versao",0,"nome","Modelo teste","motivo","Edição atrasada","documento",modelDocument(java.util.List.of(wall)))))).andExpect(status().isConflict());
        mvc.perform(get("/api/v1/workspace/modelador/modelos/"+id+"/revisoes").header("Authorization",token(admin))).andExpect(jsonPath("$.total").value(2));
    }
    @Test void modelEditorPersistsAndReopensIfcTriangleMesh() throws Exception {
        Long id=create("/modelador/modelos",Map.of("projetoObraId",ownProject(),"nome","Modelo IFC teste")).get("id").asLong();
        byte[] positions=java.nio.ByteBuffer.allocate(9*Float.BYTES).order(java.nio.ByteOrder.LITTLE_ENDIAN)
            .putFloat(0).putFloat(0).putFloat(0).putFloat(1).putFloat(0).putFloat(0).putFloat(0).putFloat(0).putFloat(1).array();
        byte[] indices=java.nio.ByteBuffer.allocate(3*Integer.BYTES).order(java.nio.ByteOrder.LITTLE_ENDIAN)
            .putInt(0).putInt(1).putInt(2).array();
        var element=modelElement("ifc-42","MALHA_IFC");element.put("largura",1);element.put("profundidade",1);element.put("altura",1);
        element.put("malhaIfc",Map.of(
            "positionsBase64",java.util.Base64.getEncoder().encodeToString(positions),
            "indicesBase64",java.util.Base64.getEncoder().encodeToString(indices),
            "plantaXZ",java.util.List.of(Map.of("x",-0.5,"z",-0.5),Map.of("x",0.5,"z",-0.5),Map.of("x",0,"z",0.5)),
            "sourceGlobalId","0J$5eUQxP8w8mO7sQyG7xA","sourceExpressId",42,"sourceType","IFCWALL","sourceName","Parede IFC teste"));
        var document=new java.util.HashMap<String,Object>();
        document.put("schemaVersao",3);document.put("pavimentos",java.util.List.of(Map.of("id","floor-1","nome","Térreo","cota",0,"altura",2.8)));
        document.put("elementos",java.util.List.of(element));
        modelSave(id,0,document);
        mvc.perform(get("/api/v1/workspace/modelador/modelos/"+id).header("Authorization",token(admin)))
            .andExpect(status().isOk()).andExpect(jsonPath("$.documento.schemaVersao").value(3))
            .andExpect(jsonPath("$.documento.elementos[0].tipo").value("MALHA_IFC"))
            .andExpect(jsonPath("$.documento.elementos[0].malhaIfc.sourceGlobalId").value("0J$5eUQxP8w8mO7sQyG7xA"))
            .andExpect(jsonPath("$.documento.elementos[0].malhaIfc.indicesBase64").value(java.util.Base64.getEncoder().encodeToString(indices)));
    }

    @Test void workspaceRealtimeStreamRequiresAuthentication() throws Exception {
        mvc.perform(get("/api/v1/workspace/eventos"))
            .andExpect(status().isUnauthorized());

        mvc.perform(get("/api/v1/workspace/eventos").header("Authorization", token(admin)))
            .andExpect(request().asyncStarted());
    }

    @Test void successfulWorkspaceWritePublishesOnlyToItsCompanyAndFailedWritePublishesNothing() throws Exception {
        var adminEvents = new java.util.ArrayList<WorkspaceChangeStream.Change>();
        var otherCompanyEvents = new java.util.ArrayList<WorkspaceChangeStream.Change>();
        try (var adminSubscription = workspaceChanges.subscribe(admin.getEmpresaId(), adminEvents::add);
             var otherSubscription = workspaceChanges.subscribe(outsider.getEmpresaId(), otherCompanyEvents::add)) {
            create("/modelador/modelos", Map.of("projetoObraId", ownProject(), "nome", "Modelo em tempo real"));

            org.junit.jupiter.api.Assertions.assertEquals(1, adminEvents.size());
            org.junit.jupiter.api.Assertions.assertEquals("workspace", adminEvents.get(0).module());
            org.junit.jupiter.api.Assertions.assertTrue(otherCompanyEvents.isEmpty());

            mvc.perform(post("/api/v1/workspace/modelador/modelos")
                    .header("Authorization", token(admin)).contentType("application/json")
                    .content(json.writeValueAsString(Map.of("projetoObraId", 999999999L, "nome", "Modelo inválido"))))
                .andExpect(status().isNotFound());

            org.junit.jupiter.api.Assertions.assertEquals(1, adminEvents.size());
            mvc.perform(get("/api/v1/workspace/modelador/modelos").param("projetoObraId", ownProject().toString())
                    .header("Authorization", token(admin)))
                .andExpect(status().isOk());
            org.junit.jupiter.api.Assertions.assertEquals(1, adminEvents.size());
        }
    }

    @Test void modelEditorRejectsDetachedAndOverlappingOpenings() throws Exception {
        Long id=create("/modelador/modelos",Map.of("projetoObraId",ownProject(),"nome","Modelo teste")).get("id").asLong();
        var wall=modelElement("wall-1","PAREDE");var a=modelElement("window-1","JANELA");var b=modelElement("window-2","JANELA");
        for(var opening:java.util.List.of(a,b)){opening.put("paredeId","wall-1");opening.put("largura",1);opening.put("altura",1);opening.put("base",1);}
        mvc.perform(put("/api/v1/workspace/modelador/modelos/"+id).header("Authorization",token(admin)).contentType("application/json").content(json.writeValueAsString(Map.of("versao",0,"nome","Modelo teste","motivo","Teste de sobreposição","documento",modelDocument(java.util.List.of(wall,a,b)))))).andExpect(status().isBadRequest());
        a.put("paredeId","missing");
        mvc.perform(put("/api/v1/workspace/modelador/modelos/"+id).header("Authorization",token(admin)).contentType("application/json").content(json.writeValueAsString(Map.of("versao",0,"nome","Modelo teste","motivo","Teste de vínculo","documento",modelDocument(java.util.List.of(wall,a)))))).andExpect(status().isBadRequest());
    }
    @Test void modelEditorScopesModelsByCompanyAndEnforcesReadOnlyProfiles() throws Exception {
        Long id=create("/modelador/modelos",Map.of("projetoObraId",ownProject(),"nome","Modelo teste")).get("id").asLong();var auditor=user(admin.getEmpresaId(),"model-auditor@test.invalid","AUDITOR");var hr=user(admin.getEmpresaId(),"model-hr@test.invalid","RH");
        mvc.perform(get("/api/v1/workspace/modelador/modelos/"+id).header("Authorization",token(outsider))).andExpect(status().isNotFound());
        mvc.perform(get("/api/v1/workspace/modelador/modelos?projetoObraId="+ownProject()).header("Authorization",token(outsider))).andExpect(status().isNotFound());
        mvc.perform(get("/api/v1/workspace/modelador/modelos/"+id).header("Authorization",token(auditor))).andExpect(status().isOk());
        mvc.perform(post("/api/v1/workspace/modelador/modelos").header("Authorization",token(auditor)).contentType("application/json").content(json.writeValueAsString(Map.of("projetoObraId",ownProject(),"nome","Tentativa")))).andExpect(status().isForbidden());
        mvc.perform(get("/api/v1/workspace/modelador/modelos/"+id).header("Authorization",token(hr))).andExpect(status().isForbidden());
    }
    @Test void modelRevisionsRestoreAsNewVersionAndCopiesRemainIndependent() throws Exception {
        Long id=create("/modelador/modelos",Map.of("projetoObraId",ownProject(),"nome","Modelo teste")).get("id").asLong();
        modelSave(id,0,modelDocument(java.util.List.of(modelElement("wall-1","PAREDE"))));
        Long copy=create("/modelador/modelos/"+id+"/duplicar",Map.of("projetoObraId",ownProject(),"nome","Alternativa teste")).get("id").asLong();
        Long first=em.createQuery("select r.id from ModeloRevisaoEntity r where r.modeloId=:id and r.numero=1",Long.class).setParameter("id",id).getSingleResult();
        mvc.perform(post("/api/v1/workspace/modelador/modelos/"+id+"/restaurar").header("Authorization",token(admin)).contentType("application/json").content(json.writeValueAsString(Map.of("versao",1,"revisaoId",first,"motivo","Retornar ao início")))).andExpect(status().isOk()).andExpect(jsonPath("$.revisao").value(3)).andExpect(jsonPath("$.documento.elementos.length()").value(0));
        mvc.perform(get("/api/v1/workspace/modelador/modelos/"+copy).header("Authorization",token(admin))).andExpect(jsonPath("$.documento.elementos.length()").value(1));
        mvc.perform(patch("/api/v1/workspace/modelador/modelos/"+copy+"/status").header("Authorization",token(admin)).contentType("application/json").content("{\"versao\":0,\"arquivado\":true}")).andExpect(status().isOk());
        mvc.perform(put("/api/v1/workspace/modelador/modelos/"+copy).header("Authorization",token(admin)).contentType("application/json").content(json.writeValueAsString(Map.of("versao",1,"nome","Alternativa teste","motivo","Modelo arquivado","documento",modelDocument(java.util.List.of()))))).andExpect(status().isConflict());
        mvc.perform(get("/api/v1/workspace/modelador/modelos?projetoObraId="+ownProject()).header("Authorization",token(admin))).andExpect(jsonPath("$.total").value(1));
    }
    @Test void modelEditorRejectsMissingFloorsNegativeDimensionsAndForeignRevisions() throws Exception {
        Long id=create("/modelador/modelos",Map.of("projetoObraId",ownProject(),"nome","Modelo teste")).get("id").asLong();var wall=modelElement("wall-1","PAREDE");wall.put("largura",-1);
        mvc.perform(put("/api/v1/workspace/modelador/modelos/"+id).header("Authorization",token(admin)).contentType("application/json").content(json.writeValueAsString(Map.of("versao",0,"nome","Modelo teste","motivo","Medida inválida","documento",modelDocument(java.util.List.of(wall)))))).andExpect(status().isBadRequest());
        wall.put("largura",5);wall.put("pavimentoId","missing");
        mvc.perform(put("/api/v1/workspace/modelador/modelos/"+id).header("Authorization",token(admin)).contentType("application/json").content(json.writeValueAsString(Map.of("versao",0,"nome","Modelo teste","motivo","Pavimento inválido","documento",modelDocument(java.util.List.of(wall)))))).andExpect(status().isBadRequest());
        Long other=create("/modelador/modelos",Map.of("projetoObraId",ownProject(),"nome","Outro modelo")).get("id").asLong();Long revision=em.createQuery("select r.id from ModeloRevisaoEntity r where r.modeloId=:id",Long.class).setParameter("id",other).getSingleResult();
        mvc.perform(post("/api/v1/workspace/modelador/modelos/"+id+"/restaurar").header("Authorization",token(admin)).contentType("application/json").content(json.writeValueAsString(Map.of("versao",0,"revisaoId",revision,"motivo","Revisão de outro modelo")))).andExpect(status().isNotFound());
    }

    private Map<String,Object> annotatedModel() {
        var wall=modelElement("wall-1","PAREDE");wall.put("x",2);wall.put("largura",4);wall.put("noInicioId","node-a");wall.put("noFimId","node-b");
        var dimension=new java.util.HashMap<String,Object>(Map.of("id","dim-1","pavimentoId","floor-1","tipo","ALINHADA","ax",0,"az",0,"bx",4,"bz",0,"afastamento",-0.4,"noAId","node-a","noBId","node-b"));
        return new java.util.HashMap<>(Map.of("schemaVersao",2,"pavimentos",java.util.List.of(Map.of("id","floor-1","nome","Térreo","cota",0,"altura",2.8)),"elementos",java.util.List.of(wall),"nos",java.util.List.of(Map.of("id","node-a","pavimentoId","floor-1","x",0,"z",0),Map.of("id","node-b","pavimentoId","floor-1","x",4,"z",0)),"cotas",java.util.List.of(dimension),"ambientes",java.util.List.of(Map.of("id","room-label","pavimentoId","floor-1","nome","Identificação teste","x",2,"z",1,"paredeIds",java.util.List.of("wall-1")))));
    }
    @Test void modelAnnotationsAndConnectedNodesPersistAndRestoreWithRevisions() throws Exception {
        Long id=create("/modelador/modelos",Map.of("projetoObraId",ownProject(),"nome","Modelo teste")).get("id").asLong();modelSave(id,0,annotatedModel());
        mvc.perform(get("/api/v1/workspace/modelador/modelos/"+id).header("Authorization",token(admin))).andExpect(status().isOk()).andExpect(jsonPath("$.documento.schemaVersao").value(2)).andExpect(jsonPath("$.documento.nos.length()").value(2)).andExpect(jsonPath("$.documento.cotas[0].noBId").value("node-b")).andExpect(jsonPath("$.documento.ambientes[0].nome").value("Identificação teste"));
        Long revision=em.createQuery("select r.id from ModeloRevisaoEntity r where r.modeloId=:id and r.numero=2",Long.class).setParameter("id",id).getSingleResult();
        modelSave(id,1,modelDocument(java.util.List.of()));
        mvc.perform(post("/api/v1/workspace/modelador/modelos/"+id+"/restaurar").header("Authorization",token(admin)).contentType("application/json").content(json.writeValueAsString(Map.of("versao",2,"revisaoId",revision,"motivo","Restaurar planta anotada")))).andExpect(status().isOk()).andExpect(jsonPath("$.documento.cotas.length()").value(1)).andExpect(jsonPath("$.documento.elementos[0].noInicioId").value("node-a"));
    }
    @Test void modelAnnotationValidationRejectsInconsistentGeometryAndDetachedDimensions() throws Exception {
        Long id=create("/modelador/modelos",Map.of("projetoObraId",ownProject(),"nome","Modelo teste")).get("id").asLong();var invalid=json.valueToTree(annotatedModel());((com.fasterxml.jackson.databind.node.ObjectNode)invalid.get("elementos").get(0)).put("largura",8);
        mvc.perform(put("/api/v1/workspace/modelador/modelos/"+id).header("Authorization",token(admin)).contentType("application/json").content(json.writeValueAsString(Map.of("versao",0,"nome","Modelo teste","motivo","Inválido","documento",invalid)))).andExpect(status().isBadRequest());
        invalid=json.valueToTree(annotatedModel());((com.fasterxml.jackson.databind.node.ObjectNode)invalid.get("cotas").get(0)).put("noAId","missing");
        mvc.perform(put("/api/v1/workspace/modelador/modelos/"+id).header("Authorization",token(admin)).contentType("application/json").content(json.writeValueAsString(Map.of("versao",0,"nome","Modelo teste","motivo","Inválido","documento",invalid)))).andExpect(status().isBadRequest());
        mvc.perform(get("/api/v1/workspace/modelador/modelos/"+id).header("Authorization",token(admin))).andExpect(jsonPath("$.revisao").value(1));
    }

    @Test void dataDiagnosisIsScopedAndDoesNotClaimFactualVerification() throws Exception {
        mvc.perform(get("/api/v1/workspace/dados/diagnostico").header("Authorization",token(admin))).andExpect(status().isOk()).andExpect(jsonPath("$.contagens.usuarios").value(2)).andExpect(jsonPath("$.contagens.obras").value(1)).andExpect(jsonPath("$.ambienteDados").value("OPERACAO")).andExpect(jsonPath("$.veracidadeComprovada").value(false));
        mvc.perform(get("/api/v1/workspace/dados/diagnostico").header("Authorization",token(engineer))).andExpect(status().isForbidden());
        var company=em.find(EmpresaEntity.class,admin.getEmpresaId());company.setAmbienteDados("HOMOLOGACAO");em.flush();
        mvc.perform(get("/api/v1/workspace/dados/diagnostico").header("Authorization",token(admin))).andExpect(jsonPath("$.ambienteDados").value("HOMOLOGACAO")).andExpect(jsonPath("$.alertas[0].codigo").value("BASE_DE_TESTE"));
    }
}
