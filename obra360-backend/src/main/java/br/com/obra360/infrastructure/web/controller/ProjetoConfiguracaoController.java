package br.com.obra360.infrastructure.web.controller;

import br.com.obra360.application.port.out.ConfiguracaoProjetoPort;
import br.com.obra360.application.usecase.GerenciarConfiguracaoProjeto;
import br.com.obra360.infrastructure.security.TenantContext;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/workspace/projetos")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('SUPER_ADMIN','GERENTE_OBRA','ENGENHEIRO','ARQUITETO','MESTRE_OBRA','ALMOXARIFE','INCORPORADOR')")
public class ProjetoConfiguracaoController {
    private final GerenciarConfiguracaoProjeto configuracao;

    @GetMapping("/{id}/configuracao")
    public Map<String, Object> resumo(@PathVariable Long id, Authentication authentication) {
        boolean includeModels = hasAny(authentication, "ROLE_SUPER_ADMIN", "ROLE_GERENTE_OBRA", "ROLE_ENGENHEIRO", "ROLE_ARQUITETO", "ROLE_MESTRE_OBRA", "ROLE_INCORPORADOR");
        boolean includeClients = hasAny(authentication, "ROLE_SUPER_ADMIN");
        return configuracao.resumo(tenant(), id, includeModels, includeClients);
    }

    @GetMapping("/{id}/configuracao/equipes-disponiveis")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','GERENTE_OBRA','ENGENHEIRO','MESTRE_OBRA')")
    public List<Map<String, Object>> equipesDisponiveis(@PathVariable Long id) { return configuracao.equipesDisponiveis(tenant(), id); }

    @PostMapping("/{id}/configuracao/equipes/{equipeId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','GERENTE_OBRA','ENGENHEIRO','MESTRE_OBRA')")
    public void copiarEquipe(@PathVariable Long id, @PathVariable Long equipeId, Authentication authentication) {
        configuracao.copiarEquipe(tenant(), user(authentication), id, equipeId);
    }

    @PostMapping("/{id}/configuracao/materiais")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','GERENTE_OBRA','ENGENHEIRO','ALMOXARIFE')")
    public void adicionarMaterial(@PathVariable Long id, @Valid @RequestBody PlannedMaterial request, Authentication authentication) {
        configuracao.adicionarMaterial(tenant(), user(authentication), id, toMaterial(request));
    }

    @PutMapping("/{id}/configuracao/materiais/{materialId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','GERENTE_OBRA','ENGENHEIRO','ALMOXARIFE')")
    public void editarMaterial(@PathVariable Long id, @PathVariable Long materialId,
            @Valid @RequestBody PlannedMaterial request, Authentication authentication) {
        configuracao.editarMaterial(tenant(), user(authentication), id, materialId, toMaterial(request));
    }

    @PutMapping("/{id}/configuracao/clientes/{acessoId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public void editarUnidadeCliente(@PathVariable Long id, @PathVariable Long acessoId,
            @Valid @RequestBody ClientUnit request, Authentication authentication) {
        configuracao.editarUnidadeCliente(tenant(), user(authentication), id, acessoId, request.unidadeImobiliariaId());
    }

    @GetMapping("/{id}/configuracao/cep/{cep}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','GERENTE_OBRA','ENGENHEIRO','ALMOXARIFE')")
    public Map<String, String> resolverCep(@PathVariable Long id, @PathVariable String cep) {
        return Map.of("localidade", configuracao.resolverCep(tenant(), id, cep));
    }

    @PostMapping("/{id}/configuracao/materiais/{materialId}/lojas")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','GERENTE_OBRA','ENGENHEIRO','ALMOXARIFE')")
    public List<Map<String, Object>> buscarLojas(@PathVariable Long id, @PathVariable Long materialId,
            @Valid @RequestBody StoreSearch request) throws java.io.IOException, InterruptedException {
        return configuracao.buscarLojas(tenant(), id, materialId, request.cep());
    }

    @GetMapping("/{id}/configuracao/opcoes")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','GERENTE_OBRA','ENGENHEIRO','INCORPORADOR')")
    public Map<String, Object> opcoes(@PathVariable Long id) { return configuracao.opcoes(tenant(), id); }

    @PutMapping("/{id}/responsaveis")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','GERENTE_OBRA','ENGENHEIRO','INCORPORADOR')")
    public Map<String, Object> atribuir(@PathVariable Long id, @Valid @RequestBody AssignmentRequest request, Authentication authentication) {
        var employees = request.funcionarios().stream().map(item -> new ConfiguracaoProjetoPort.FuncionarioAtribuicao(item.funcionarioId(), item.equipeId())).toList();
        return configuracao.atribuir(tenant(), user(authentication), id, request.equipeId(), employees, request.motivo());
    }

    @PutMapping("/{id}/configuracao/{etapa}/dispensa")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','GERENTE_OBRA','ENGENHEIRO','INCORPORADOR')")
    public Map<String, Object> dispensar(@PathVariable Long id, @PathVariable String etapa,
            @Valid @RequestBody WaiverRequest request, Authentication authentication) {
        return configuracao.dispensar(tenant(), user(authentication), id, etapa, request.justificativa());
    }

    private long tenant() { Long value = TenantContext.getCurrentTenant(); if (value == null) throw new org.springframework.web.server.ResponseStatusException(HttpStatus.UNAUTHORIZED); return value; }
    private long user(Authentication authentication) { return Long.parseLong(authentication.getName()); }
    private boolean hasAny(Authentication authentication, String... roles) {
        var allowed = java.util.Set.of(roles);
        return authentication.getAuthorities().stream().anyMatch(authority -> allowed.contains(authority.getAuthority()));
    }
    private ConfiguracaoProjetoPort.MaterialPlanejado toMaterial(PlannedMaterial request) {
        return new ConfiguracaoProjetoPort.MaterialPlanejado(request.nome(), request.quantidade(), request.unidade());
    }

    public record ClientUnit(@NotNull @Positive Long unidadeImobiliariaId) { }
    public record PlannedMaterial(@NotBlank @Size(max = 120) String nome,
            @NotNull @DecimalMin("0.001") @Digits(integer = 12, fraction = 3) java.math.BigDecimal quantidade,
            @NotBlank @Size(max = 24) String unidade) { }
    public record StoreSearch(@NotBlank @Pattern(regexp = "[0-9]{5}-?[0-9]{3}") String cep) { }
    public record EmployeeAssignment(@NotNull @Positive Long funcionarioId, @Positive Long equipeId) { }
    public record AssignmentRequest(@Positive Long equipeId, @NotEmpty @Size(max = 500) List<@Valid EmployeeAssignment> funcionarios,
            @NotBlank @Size(max = 500) String motivo) { }
    public record WaiverRequest(@NotBlank @Size(min = 5, max = 300) String justificativa) { }
}
