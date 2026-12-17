package br.com.obra360.infrastructure.web.controller;

import br.com.obra360.infrastructure.security.TenantContext;
import br.com.obra360.application.model.MaterialPlanejadoNovo;
import br.com.obra360.application.model.AtribuicaoResponsaveisProjeto;
import br.com.obra360.application.model.FuncionarioAtribuicaoProjeto;
import br.com.obra360.application.model.EquipeDisponivelProjeto;
import br.com.obra360.application.model.OpcoesConfiguracaoProjeto;
import br.com.obra360.application.model.LojaMaterialProjeto;
import br.com.obra360.application.usecase.PlanejarMaterialProjeto;
import br.com.obra360.application.usecase.AtualizarMaterialPlanejadoProjeto;
import br.com.obra360.application.usecase.CopiarEquipeProjeto;
import br.com.obra360.application.usecase.AtualizarUnidadeAcessoCliente;
import br.com.obra360.application.usecase.AtribuirResponsaveisProjetoUseCase;
import br.com.obra360.application.usecase.DispensarEtapaProjeto;
import br.com.obra360.application.usecase.ListarEquipesDisponiveisProjeto;
import br.com.obra360.application.usecase.ListarOpcoesConfiguracaoProjeto;
import br.com.obra360.application.usecase.ResolverCepProjeto;
import br.com.obra360.application.usecase.BuscarLojasMaterialProjeto;
import br.com.obra360.application.usecase.ConsultarConfiguracaoProjeto;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import java.util.*;

@RestController @RequestMapping("/api/v1/workspace/projetos") @RequiredArgsConstructor
@PreAuthorize("hasAnyRole('SUPER_ADMIN','GERENTE_OBRA','ENGENHEIRO','ARQUITETO','MESTRE_OBRA','ALMOXARIFE','INCORPORADOR')")
public class ProjetoConfiguracaoController {
    private final PlanejarMaterialProjeto planejarMaterialProjeto;
    private final AtualizarMaterialPlanejadoProjeto atualizarMaterialPlanejadoProjeto;
    private final CopiarEquipeProjeto copiarEquipeProjeto;
    private final AtualizarUnidadeAcessoCliente atualizarUnidadeAcessoCliente;
    private final AtribuirResponsaveisProjetoUseCase atribuirResponsaveisProjeto;
    private final DispensarEtapaProjeto dispensarEtapaProjeto;
    private final ListarEquipesDisponiveisProjeto listarEquipesDisponiveis;
    private final ListarOpcoesConfiguracaoProjeto listarOpcoesConfiguracao;
    private final ResolverCepProjeto resolverCepProjeto;
    private final BuscarLojasMaterialProjeto buscarLojasMaterialProjeto;
    private final ConsultarConfiguracaoProjeto consultarConfiguracaoProjeto;

    private Long tenant(){return TenantContext.getCurrentTenant();}
    @GetMapping("/{id}/configuracao")
    public Map<String,Object> summary(@PathVariable Long id, Authentication auth){
        boolean includeModels = auth.getAuthorities().stream().anyMatch(authority -> Set.of("ROLE_SUPER_ADMIN", "ROLE_GERENTE_OBRA", "ROLE_ENGENHEIRO", "ROLE_ARQUITETO", "ROLE_MESTRE_OBRA", "ROLE_INCORPORADOR").contains(authority.getAuthority()));
        boolean includeClients = auth.getAuthorities().stream().anyMatch(authority -> authority.getAuthority().equals("ROLE_SUPER_ADMIN"));
        return consultarConfiguracaoProjeto.executar(tenant(), id, includeModels, includeClients).dados();
    }

    @GetMapping("/{id}/configuracao/equipes-disponiveis")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','GERENTE_OBRA','ENGENHEIRO','MESTRE_OBRA')")
    public List<EquipeDisponivelProjeto> availableTeams(@PathVariable Long id) {
        return listarEquipesDisponiveis.executar(tenant(), id);
    }

    @PostMapping("/{id}/configuracao/equipes/{equipeId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','GERENTE_OBRA','ENGENHEIRO','MESTRE_OBRA')")
    public void copyTeam(@PathVariable Long id, @PathVariable Long equipeId, Authentication auth) {
        copiarEquipeProjeto.executar(tenant(), id, equipeId, Long.valueOf(auth.getName()));
    }

    @PostMapping("/{id}/configuracao/materiais")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','GERENTE_OBRA','ENGENHEIRO','ALMOXARIFE')")
    public void addMaterial(@PathVariable Long id, @Valid @RequestBody PlannedMaterial request, Authentication auth) {
        planejarMaterialProjeto.executar(tenant(), id, Long.valueOf(auth.getName()),
            new MaterialPlanejadoNovo(request.nome(), request.quantidade(), request.unidade()));
    }

    @PutMapping("/{id}/configuracao/materiais/{materialId:\\d+}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','GERENTE_OBRA','ENGENHEIRO','ALMOXARIFE')")
    public void editMaterial(@PathVariable Long id, @PathVariable Long materialId,
            @Valid @RequestBody PlannedMaterial request, Authentication auth) {
        atualizarMaterialPlanejadoProjeto.executar(tenant(), id, materialId, Long.valueOf(auth.getName()),
            new MaterialPlanejadoNovo(request.nome(), request.quantidade(), request.unidade()));
    }

    @PutMapping("/{id}/configuracao/clientes/{acessoId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public void editClientUnit(@PathVariable Long id, @PathVariable Long acessoId,
            @Valid @RequestBody ClientUnit request, Authentication auth) {
        atualizarUnidadeAcessoCliente.executar(tenant(), id, acessoId, request.unidadeImobiliariaId(),
            Long.valueOf(auth.getName()));
    }

    public record ClientUnit(@NotNull @Positive Long unidadeImobiliariaId) {}

    @GetMapping("/{id}/configuracao/cep/{cep}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','GERENTE_OBRA','ENGENHEIRO','ALMOXARIFE')")
    public Map<String, String> resolveCep(@PathVariable Long id, @PathVariable String cep) {
        return Map.of("localidade", resolverCepProjeto.executar(tenant(), id, cep));
    }

    @PostMapping("/{id}/configuracao/materiais/{materialId}/lojas")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','GERENTE_OBRA','ENGENHEIRO','ALMOXARIFE')")
    public List<LojaMaterialProjeto> findStores(@PathVariable Long id, @PathVariable Long materialId,
            @Valid @RequestBody StoreSearch request) throws java.io.IOException, InterruptedException {
        return buscarLojasMaterialProjeto.executar(tenant(), id, materialId, request.localidade().trim());
    }

    public record PlannedMaterial(@NotBlank @Size(max=120) String nome,
        @NotNull @DecimalMin("0.001") @Digits(integer=12,fraction=3) java.math.BigDecimal quantidade,
        @NotBlank @Size(max=24) String unidade) {}
    public record StoreSearch(@NotBlank @Size(min=3,max=100) String localidade) {}

    @GetMapping("/{id}/configuracao/opcoes")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','GERENTE_OBRA','ENGENHEIRO','INCORPORADOR')")
    public OpcoesConfiguracaoProjeto options(@PathVariable Long id){
        return listarOpcoesConfiguracao.executar(tenant(), id);
    }
    @PutMapping("/{id}/responsaveis")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','GERENTE_OBRA','ENGENHEIRO','INCORPORADOR')")
    public Map<String,Object> assign(@PathVariable Long id,@Valid @RequestBody AssignmentRequest r,Authentication auth){
        var assignments = r.funcionarios().stream()
            .map(entry -> new FuncionarioAtribuicaoProjeto(entry.funcionarioId(), entry.equipeId())).toList();
        var command = new AtribuicaoResponsaveisProjeto(r.equipeId(), assignments, r.motivo());
        int updated = atribuirResponsaveisProjeto.executar(tenant(), id, Long.valueOf(auth.getName()), command);
        return Map.of("vinculados", updated);
    }

    @PutMapping("/{id}/configuracao/{etapa}/dispensa")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','GERENTE_OBRA','ENGENHEIRO','INCORPORADOR')")
    public Map<String,Object> waive(@PathVariable Long id,@PathVariable String etapa,@Valid @RequestBody WaiverRequest r,Authentication auth){
        try {
            dispensarEtapaProjeto.executar(tenant(), id, etapa, r.justificativa().trim(), Long.valueOf(auth.getName()));
        } catch (IllegalArgumentException ex) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, ex.getMessage());
        }
        return Map.of("etapa",etapa,"status","NAO_SE_APLICA");
    }
    public record EmployeeAssignment(@NotNull @Positive Long funcionarioId,@Positive Long equipeId){}
    public record AssignmentRequest(@Positive Long equipeId,@NotEmpty @Size(max=500) List<@Valid EmployeeAssignment> funcionarios,@NotBlank @Size(max=500) String motivo){}
    public record WaiverRequest(@NotBlank @Size(min=5,max=300) String justificativa){}
}
