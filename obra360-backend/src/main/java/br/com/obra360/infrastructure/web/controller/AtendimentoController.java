package br.com.obra360.infrastructure.web.controller;

import br.com.obra360.application.port.out.AtendimentoPort;
import br.com.obra360.application.usecase.GerenciarAtendimento;
import br.com.obra360.infrastructure.security.TenantContext;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.HttpStatus;
import java.util.List;

@RestController @RequestMapping("/api/v1/workspace/atendimento")
@RequiredArgsConstructor @PreAuthorize("isAuthenticated()")
public class AtendimentoController {
    private final GerenciarAtendimento service;
    @GetMapping public List<AtendimentoPort.Solicitacao> list(Authentication a) { return service.listar(empresa(), usuario(a), admin(a)); }
    @GetMapping("/pagina") public AtendimentoPort.Pagina page(Authentication a,
        @RequestParam(defaultValue="0") int page, @RequestParam(defaultValue="20") int size,
        @RequestParam(required=false) String status, @RequestParam(required=false) String categoria) {
        return service.paginar(empresa(), usuario(a), admin(a), page, size, status, categoria);
    }
    @PostMapping @ResponseStatus(HttpStatus.CREATED)
    public AtendimentoPort.Solicitacao create(@Valid @RequestBody NovaSolicitacao r,Authentication a) {
        return service.abrir(empresa(), usuario(a), r.categoria(), r.assunto(), r.descricao());
    }
    @PatchMapping("/{id}") @PreAuthorize("hasRole('SUPER_ADMIN')")
    public AtendimentoPort.Solicitacao update(@PathVariable Long id,@Valid @RequestBody Resposta r,Authentication a) {
        return service.responder(empresa(), id, usuario(a), r.versao(), r.status(), r.resposta());
    }
    private static Long empresa() { return TenantContext.getCurrentTenant(); }
    private static Long usuario(Authentication a) { return Long.valueOf(a.getName()); }
    private static boolean admin(Authentication a) { return a.getAuthorities().stream().anyMatch(r -> r.getAuthority().equals("ROLE_SUPER_ADMIN")); }
    public record NovaSolicitacao(@NotBlank String categoria,@NotBlank @Size(max=150) String assunto,@NotBlank @Size(max=4000) String descricao) {}
    public record Resposta(@NotBlank String status,@NotBlank @Size(max=4000) String resposta,@Min(0) long versao) {}
}
