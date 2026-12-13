package br.com.obra360.infrastructure.web.controller;

import br.com.obra360.domain.entity.*;
import br.com.obra360.application.service.HistoricoAtividadesService;
import br.com.obra360.application.usecase.ConsultarWorkspaceOverview;
import br.com.obra360.application.usecase.ConsultarWorkspaceOptions;
import br.com.obra360.application.usecase.ConsultarDetalhesWorkspace;
import br.com.obra360.application.usecase.ListarRegistrosWorkspace;
import br.com.obra360.application.usecase.GerenciarAcessosExternos;
import br.com.obra360.infrastructure.security.TenantContext;
import jakarta.persistence.EntityManager;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.*;

/** Database-backed operations. No fixtures or cross-organization queries. */
@RestController
@RequestMapping("/api/v1/workspace")
@RequiredArgsConstructor
@Transactional(readOnly = true)
@PreAuthorize("hasAnyRole('SUPER_ADMIN','GERENTE_OBRA','ENGENHEIRO','ARQUITETO','MESTRE_OBRA','ALMOXARIFE','FINANCEIRO','AUDITOR','INCORPORADOR')")
public class WorkspaceController {
    private final ConsultarWorkspaceOverview overview;
    private final ConsultarWorkspaceOptions workspaceOptions;
    private final GerenciarAcessosExternos acessosExternos;
    private final EntityManager em;
    private final br.com.obra360.application.service.LicencaService licenca;
    private final br.com.obra360.application.service.PlanningDates dates;
    private final ConsultarDetalhesWorkspace workspaceDetails;
    private final ListarRegistrosWorkspace workspaceLists;
    private final HistoricoAtividadesService history;
    private final br.com.obra360.application.service.NotificacaoService notifications;
    private static final Set<String> RESOURCES = Set.of("acessos", "fornecedores", "movimentacoes", "consumos", "usuarios",
        "projetos", "estoque", "documentos", "cronograma", "qualidade", "equipes", "unidades", "contratos",
        "cotacoes", "compras", "coberturas", "auditoria", "ordens", "garantias");

    @GetMapping("/sessao")
    @PreAuthorize("isAuthenticated()")
    public Map<String, Object> session(Authentication auth) {
        return overview.sessao(Long.parseLong(auth.getName()), TenantContext.getCurrentTenant());
    }

    private void checkResource(String resource, Authentication auth) {
        if (!RESOURCES.contains(resource)) throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        if (resource.equals("compras") && auth.getAuthorities().stream().noneMatch(a -> Set.of("ROLE_SUPER_ADMIN","ROLE_GERENTE_OBRA","ROLE_FINANCEIRO","ROLE_INCORPORADOR","ROLE_AUDITOR","ROLE_ALMOXARIFE").contains(a.getAuthority())))
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        if (Set.of("usuarios","acessos").contains(resource) && auth.getAuthorities().stream().noneMatch(a -> a.getAuthority().equals("ROLE_SUPER_ADMIN"))) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }
        if (Set.of("auditoria", "contratos", "cotacoes", "unidades").contains(resource) &&
            auth.getAuthorities().stream().noneMatch(a -> Set.of("ROLE_SUPER_ADMIN", "ROLE_GERENTE_OBRA", "ROLE_FINANCEIRO", "ROLE_AUDITOR", "ROLE_INCORPORADOR").contains(a.getAuthority()))) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }
    }

    @GetMapping("/opcoes/{resource}")
    public List<Map<String,Object>> options(@PathVariable String resource,@RequestParam(defaultValue="") String q,
        @RequestParam(required=false) Long projetoObraId,@RequestParam(required=false) Long contratoServicoId,
        @RequestParam(required=false) Long ordemServicoId,Authentication auth) {
        if(resource.matches("propostas-[0-9]{1,18}")) {
            checkResource("cotacoes",auth);
            long requisicaoId = Long.parseLong(resource.substring("propostas-".length()));
            return workspaceOptions.propostas(TenantContext.getCurrentTenant(), requisicaoId, q);
        }
        return workspaceOptions.buscar(TenantContext.getCurrentTenant(), resource, q,
                projetoObraId, contratoServicoId, ordemServicoId);
    }

    @GetMapping("/resumo")
    public Map<String,Object> summary() {
        var result=overview.resumo(TenantContext.getCurrentTenant());
        return Map.of("ordensAbertas",result.ordensAbertas(),"ordensAtrasadas",result.ordensAtrasadas(),
                "materiaisAbaixoMinimo",result.materiaisAbaixoMinimo(),"custoConsumido",result.custoConsumido());
    }

    @GetMapping("/detalhes/{resource}/{id}")
    public Map<String,Object> details(@PathVariable String resource,@PathVariable Long id,
        @RequestParam(defaultValue="") String secao,@RequestParam(defaultValue="0") int page,Authentication auth) {
        checkResource(resource,auth);
        Set<String> readable = new HashSet<>();
        for (String related : RESOURCES) {
            try {checkResource(related,auth); readable.add(related);}
            catch(ResponseStatusException ex){if(ex.getStatusCode().value()!=403)throw ex;}
        }
        boolean models=auth.getAuthorities().stream().anyMatch(a->Set.of("ROLE_SUPER_ADMIN","ROLE_GERENTE_OBRA","ROLE_ENGENHEIRO","ROLE_ARQUITETO","ROLE_MESTRE_OBRA","ROLE_AUDITOR","ROLE_INCORPORADOR").contains(a.getAuthority()));
        return workspaceDetails.executar(TenantContext.getCurrentTenant(),resource,id,secao,page,readable,models);
    }

    @GetMapping("/registros/{resource:^(?!projetos$).+}")
    public Map<String, Object> list(@PathVariable String resource, @RequestParam(defaultValue = "0") int page,
                                    @RequestParam(defaultValue = "25") int size,
                                    @RequestParam(required = false) Long usuarioId,
                                    @RequestParam(required = false) String acao,
                                    @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) OffsetDateTime inicio,
                                    @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) OffsetDateTime fim,
                                    Authentication auth) {
        checkResource(resource, auth);
        if (page < 0 || page > 1000000 || size < 1 || size > 100) throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        if (resource.equals("acessos")) {
            var result = acessosExternos.listar(TenantContext.getCurrentTenant(), page, size);
            var items = result.items().stream().map(access -> {
                var item = new LinkedHashMap<String,Object>();
                item.put("id", access.id()); item.put("usuarioId", access.usuarioId()); item.put("usuarioNome", access.usuarioNome());
                item.put("perfil", access.perfil()); item.put("projetoObraId", access.projetoObraId()); item.put("projetoNome", access.projetoNome());
                item.put("unidadeImobiliariaId", access.unidadeImobiliariaId()); item.put("unidadeCodigo", access.unidadeCodigo());
                item.put("fornecedorB2bId", access.fornecedorB2bId()); item.put("fornecedorNome", access.fornecedorNome());
                return item;
            }).toList();
            return Map.of("items", items, "total", result.total(), "page", result.page(), "size", result.size());
        }
        Long tenant = TenantContext.getCurrentTenant();
        if (resource.equals("auditoria")) {
            if ((usuarioId != null && usuarioId < 1) || (acao != null && acao.length() > 50)
                || (inicio != null && fim != null && !inicio.isBefore(fim))) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Filtros de auditoria inválidos.");
            }
            return history.list(tenant, new HistoricoAtividadesService.Filter(usuarioId, acao, inicio, fim), page, size);
        }
        var result = workspaceLists.executar(tenant, resource, page, size);
        return Map.of("items", result.items(), "total", result.total(), "page", result.page(), "size", result.size());
    }

    @PostMapping("/projetos")
    @ResponseStatus(HttpStatus.CREATED)
    @Transactional
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','GERENTE_OBRA','INCORPORADOR')")
    public ProjetoObraEntity createProject(@Valid @RequestBody ProjectRequest request, Authentication auth) {
        licenca.project(TenantContext.getCurrentTenant());
        dates.newPeriod(request.dataInicio(),request.dataPrevisaoFim());
        var engineer = em.find(UsuarioEntity.class, request.engenheiroResponsavelId());
        if (engineer == null || !Objects.equals(engineer.getEmpresaId(), TenantContext.getCurrentTenant()) ||
            !Boolean.TRUE.equals(engineer.getAtivo()) || !Set.of("ENGENHEIRO", "GERENTE_OBRA").contains(engineer.getPerfil())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Informe um engenheiro ativo da sua empresa.");
        }
        var project = ProjetoObraEntity.builder().empresaId(TenantContext.getCurrentTenant())
            .engenheiroResponsavelId(engineer.getId()).nome(request.nome().trim()).vgvEstimado(request.vgvEstimado())
            .areaTotalM2(request.areaTotalM2()).dataInicio(request.dataInicio()).dataPrevisaoFim(request.dataPrevisaoFim()).build();
        em.persist(project);
        em.persist(LogAuditoriaEntity.builder().empresaId(TenantContext.getCurrentTenant()).usuarioId(Long.valueOf(auth.getName()))
            .acao("CRIAR_PROJETO").entidadeAfetada("projeto_obra").entidadeId(project.getId()).build());
        notifications.notifyProject(project.getId(),Long.valueOf(auth.getName()),"projeto:"+project.getId()+":criado","Novo projeto criado: "+project.getNome()+".",Set.of("SUPER_ADMIN","GERENTE_OBRA","ENGENHEIRO","ARQUITETO","MESTRE_OBRA","ALMOXARIFE","INCORPORADOR"));
        return project;
    }

    @GetMapping("/engenheiros")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','GERENTE_OBRA','INCORPORADOR')")
    public List<Map<String, Object>> engineers() {
        return overview.engenheiros(TenantContext.getCurrentTenant()).stream()
                .map(engineer -> Map.<String,Object>of("id",engineer.id(),"nome",engineer.nome())).toList();
    }

    @PutMapping("/projetos/{id}") @Transactional
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','GERENTE_OBRA','INCORPORADOR')")
    public ProjetoObraEntity updateProject(@PathVariable Long id,@Valid @RequestBody ProjectRequest r,Authentication a) {
        var p=em.find(ProjetoObraEntity.class,id,jakarta.persistence.LockModeType.PESSIMISTIC_WRITE);
        if(p==null || !TenantContext.getCurrentTenant().equals(p.getEmpresaId())) throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        dates.changedPeriod(r.dataInicio(),r.dataPrevisaoFim(),p.getDataInicio(),p.getDataPrevisaoFim());
        var engineer=em.find(UsuarioEntity.class,r.engenheiroResponsavelId());
        if(engineer==null || !p.getEmpresaId().equals(engineer.getEmpresaId()) || !Boolean.TRUE.equals(engineer.getAtivo()) || !Set.of("ENGENHEIRO","GERENTE_OBRA").contains(engineer.getPerfil()) || r.dataPrevisaoFim().isBefore(r.dataInicio())) throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        Long oldEngineer=p.getEngenheiroResponsavelId();p.setNome(r.nome().trim());p.setEngenheiroResponsavelId(r.engenheiroResponsavelId());p.setVgvEstimado(r.vgvEstimado());p.setAreaTotalM2(r.areaTotalM2());p.setDataInicio(r.dataInicio());p.setDataPrevisaoFim(r.dataPrevisaoFim());
        em.persist(LogAuditoriaEntity.builder().empresaId(p.getEmpresaId()).usuarioId(Long.valueOf(a.getName())).acao("ATUALIZAR_PROJETO").entidadeAfetada("projeto_obra").entidadeId(id).build());
        if(!Objects.equals(oldEngineer,p.getEngenheiroResponsavelId())){
            String event="projeto:"+id+":responsavel:"+oldEngineer+":"+p.getEngenheiroResponsavelId();
            notifications.sendOnce(oldEngineer,event+":anterior","Sua responsabilidade pelo projeto "+p.getNome()+" foi encerrada.");
            notifications.notifyProject(id,Long.valueOf(a.getName()),event+":novo","Você foi definido como engenheiro responsável pelo projeto "+p.getNome()+".",Set.of("SUPER_ADMIN","GERENTE_OBRA","ENGENHEIRO"));
        }
        return p;
    }

    public record ProjectRequest(@NotBlank @Size(max = 150) String nome, @NotNull @Positive Long engenheiroResponsavelId,
        @NotNull @DecimalMin("0") @Digits(integer = 13, fraction = 2) BigDecimal vgvEstimado,
        @NotNull @DecimalMin(value = "0", inclusive = false) @Digits(integer = 10, fraction = 2) BigDecimal areaTotalM2,
        @NotNull LocalDate dataInicio, @NotNull LocalDate dataPrevisaoFim) {}
}
