package br.com.obra360.infrastructure.web.controller;

import br.com.obra360.application.service.ExclusaoCadastroService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.transaction.annotation.Transactional;
import br.com.obra360.application.usecase.ArquivarProjeto;
import br.com.obra360.infrastructure.security.TenantContext;

@RestController @RequestMapping("/api/v1/workspace")
public class ExclusaoCadastroController {
    private final ExclusaoCadastroService service;
    private final ArquivarProjeto arquivarProjeto;
    public ExclusaoCadastroController(ExclusaoCadastroService service, ArquivarProjeto arquivarProjeto){this.service=service;this.arquivarProjeto=arquivarProjeto;}
    @PostMapping("/projetos/{id}/arquivar") @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','GERENTE_OBRA','INCORPORADOR')")
    @Transactional
    public void project(@PathVariable Long id,@Valid @RequestBody Confirmation r,Authentication a){arquivarProjeto.executar(TenantContext.getCurrentTenant(),id,r.confirmacao(),Long.valueOf(a.getName()));}
    @PostMapping("/fornecedores/{id}/arquivar") @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','GERENTE_OBRA','FINANCEIRO','INCORPORADOR')")
    public void supplier(@PathVariable Long id,@Valid @RequestBody Confirmation r,Authentication a){service.supplier(id,r.confirmacao(),Long.valueOf(a.getName()));}
    @PostMapping("/estoque/{id}/arquivar") @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','GERENTE_OBRA','ENGENHEIRO','ALMOXARIFE')")
    public void stock(@PathVariable Long id,@Valid @RequestBody Confirmation r,Authentication a){service.stock(id,r.confirmacao(),Long.valueOf(a.getName()));}
    @PostMapping("/equipes/{id}/arquivar") @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','GERENTE_OBRA','ENGENHEIRO','MESTRE_OBRA')")
    public void team(@PathVariable Long id,@Valid @RequestBody Confirmation r,Authentication a){service.team(id,r.confirmacao(),Long.valueOf(a.getName()));}
    public record Confirmation(@NotBlank @Size(max=255) String confirmacao){}
}
