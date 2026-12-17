package br.com.obra360.infrastructure.web.controller;

import br.com.obra360.application.port.out.CurrentTenantPort;
import br.com.obra360.application.port.out.CurrentActorPort;
import br.com.obra360.application.usecase.ConsultarDetalhesWorkspace;
import br.com.obra360.application.usecase.ConsultarResumoWorkspace;
import br.com.obra360.application.usecase.ListarRegistrosWorkspace;
import br.com.obra360.application.usecase.BuscarOpcoesWorkspace;
import br.com.obra360.application.usecase.ListarEngenheirosWorkspace;
import br.com.obra360.application.usecase.ConsultarSessaoWorkspace;
import br.com.obra360.application.usecase.ListarAuditoriaWorkspace;
import br.com.obra360.application.model.WorkspaceAuditFilter;
import br.com.obra360.application.model.WorkspaceAuditPage;
import br.com.obra360.application.model.WorkspaceOptionsQuery;
import br.com.obra360.application.model.ResumoOperacionalWorkspace;
import br.com.obra360.infrastructure.web.dto.WorkspaceOptionResponse;
import br.com.obra360.infrastructure.web.dto.WorkspaceRecordResponse;
import br.com.obra360.application.usecase.CriarProjeto;
import br.com.obra360.application.usecase.AtualizarProjeto;
import br.com.obra360.application.model.ProjetoCriado;
import br.com.obra360.application.model.ProjetoNovo;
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
import static br.com.obra360.infrastructure.persistence.readmodel.WorkspaceResourceQueries.QUERIES;

/** Database-backed operations. No fixtures or cross-organization queries. */
@RestController
@RequestMapping("/api/v1/workspace")
@RequiredArgsConstructor
@Transactional(readOnly = true)
@PreAuthorize("hasAnyRole('SUPER_ADMIN','GERENTE_OBRA','ENGENHEIRO','ARQUITETO','MESTRE_OBRA','ALMOXARIFE','FINANCEIRO','AUDITOR','INCORPORADOR')")
public class WorkspaceController {
    private final CurrentTenantPort currentTenant;
    private final CurrentActorPort currentActor;
    private final CriarProjeto criarProjeto;
    private final AtualizarProjeto atualizarProjeto;
    private final ConsultarDetalhesWorkspace details;
    private final ConsultarResumoWorkspace workspaceSummary;
    private final ListarRegistrosWorkspace workspaceRecords;
    private final BuscarOpcoesWorkspace workspaceOptions;
    private final ListarEngenheirosWorkspace workspaceEngineers;
    private final ConsultarSessaoWorkspace workspaceSession;
    private final ListarAuditoriaWorkspace workspaceAudit;

    @GetMapping("/sessao")
    @PreAuthorize("isAuthenticated()")
    public Map<String, Object> session(Authentication auth) {
        var session = workspaceSession.executar();
        return Map.of("id", session.id(), "nome", session.nome(), "email", session.email(), "perfil", session.perfil(),
            "empresa", session.empresa(), "exigeTrocaSenha", session.exigeTrocaSenha(), "googleVinculado", session.googleVinculado());
    }

    private void checkResource(String resource, Authentication auth) {
        if (!QUERIES.containsKey(resource)) throw new ResponseStatusException(HttpStatus.NOT_FOUND);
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
    public List<WorkspaceOptionResponse> options(@PathVariable String resource,@RequestParam(defaultValue="") String q,
        @RequestParam(required=false) Long projetoObraId,@RequestParam(required=false) Long contratoServicoId,
        @RequestParam(required=false) Long ordemServicoId,Authentication auth) {
        if(resource.matches("propostas-[0-9]{1,18}")) checkResource("cotacoes",auth);
        return workspaceOptions.executar(new WorkspaceOptionsQuery(resource,q,projetoObraId,contratoServicoId,ordemServicoId))
            .stream().map(WorkspaceOptionResponse::from).toList();
    }

    @GetMapping("/resumo")
    public ResumoOperacionalWorkspace summary() {
        return workspaceSummary.executar();
    }

    @GetMapping("/detalhes/{resource}/{id}")
    public Map<String,Object> details(@PathVariable String resource,@PathVariable Long id,
        @RequestParam(defaultValue="") String secao,@RequestParam(defaultValue="0") int page,Authentication auth) {
        checkResource(resource,auth);
        if(id<1 || page<0 || page>100000 || secao.length()>40)throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        Set<String> readable=new HashSet<>();
        for(String related:QUERIES.keySet()){
            try {checkResource(related,auth);readable.add(related);}
            catch(ResponseStatusException ex){if(ex.getStatusCode().value()!=403)throw ex;}
        }
        boolean models=auth.getAuthorities().stream().anyMatch(a->Set.of("ROLE_SUPER_ADMIN","ROLE_GERENTE_OBRA","ROLE_ENGENHEIRO","ROLE_ARQUITETO","ROLE_MESTRE_OBRA","ROLE_AUDITOR","ROLE_INCORPORADOR").contains(a.getAuthority()));
        return details.executar(resource,id,secao,page,readable,models);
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
        if (resource.equals("auditoria")) {
            WorkspaceAuditPage result = workspaceAudit.executar(new WorkspaceAuditFilter(usuarioId, acao, inicio, fim), page, size);
            return Map.of("items", result.items(), "total", result.total(), "page", result.page(), "size", result.size());
        }
        var result = workspaceRecords.executar(resource, page, size);
        return Map.of("items", result.items().stream().map(WorkspaceRecordResponse::from).toList(),
            "total", result.total(), "page", result.page(), "size", result.size());
    }

    @PostMapping("/projetos")
    @ResponseStatus(HttpStatus.CREATED)
    @Transactional
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','GERENTE_OBRA','INCORPORADOR')")
    public ProjetoCriado createProject(@Valid @RequestBody ProjectRequest request) {
        return criarProjeto.executar(currentTenant.currentTenantId(), currentActor.currentActor().userId(),
                new ProjetoNovo(request.nome(), request.engenheiroResponsavelId(), request.vgvEstimado(),
                        request.areaTotalM2(), request.dataInicio(), request.dataPrevisaoFim()));
    }

    @GetMapping("/engenheiros")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','GERENTE_OBRA','INCORPORADOR')")
    public List<br.com.obra360.application.model.WorkspaceEngineerOption> engineers() {
        return workspaceEngineers.executar();
    }

    @PutMapping("/projetos/{id}") @Transactional
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','GERENTE_OBRA','INCORPORADOR')")
    public ProjetoCriado updateProject(@PathVariable Long id,@Valid @RequestBody ProjectRequest r) {
        return atualizarProjeto.executar(currentTenant.currentTenantId(), currentActor.currentActor().userId(), id,
                new ProjetoNovo(r.nome(), r.engenheiroResponsavelId(), r.vgvEstimado(), r.areaTotalM2(),
                        r.dataInicio(), r.dataPrevisaoFim()));
    }

    public record ProjectRequest(@NotBlank @Size(max = 150) String nome, @NotNull @Positive Long engenheiroResponsavelId,
        @NotNull @DecimalMin("0") @Digits(integer = 13, fraction = 2) BigDecimal vgvEstimado,
        @NotNull @DecimalMin(value = "0", inclusive = false) @Digits(integer = 10, fraction = 2) BigDecimal areaTotalM2,
        @NotNull LocalDate dataInicio, @NotNull LocalDate dataPrevisaoFim) {}
}
