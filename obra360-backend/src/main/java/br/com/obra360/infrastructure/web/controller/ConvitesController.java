package br.com.obra360.infrastructure.web.controller;

import br.com.obra360.application.usecase.GerenciarConvites;
import br.com.obra360.infrastructure.security.TenantContext;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class ConvitesController {
    private final GerenciarConvites convites;

    @GetMapping("/workspace/convites")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public List<Map<String, Object>> list() {
        return convites.listar(TenantContext.getCurrentTenant()).stream()
                .map(c -> Map.<String, Object>of("id", c.id(), "email", c.email(), "perfil", c.perfil(),
                        "expiraEm", c.expiraEm(), "usado", c.usado(), "revogado", c.revogado()))
                .toList();
    }

    @PostMapping("/workspace/convites")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public ResponseEntity<Map<String, String>> create(@Valid @RequestBody NovoConvite request, Authentication authentication) {
        var criado = convites.criar(TenantContext.getCurrentTenant(), Long.valueOf(authentication.getName()),
                request.email(), request.perfil());
        return ResponseEntity.status(HttpStatus.CREATED).cacheControl(CacheControl.noStore())
                .body(Map.of("id", criado.id(), "token", criado.token()));
    }

    @DeleteMapping("/workspace/convites/{id}")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void revoke(@PathVariable String id, Authentication authentication) {
        convites.revogar(id, TenantContext.getCurrentTenant(), Long.valueOf(authentication.getName()));
    }

    @PostMapping("/auth/aceitar-convite")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void accept(@Valid @RequestBody Aceitar request) {
        convites.aceitar(request.token(), request.nome(), request.senha());
    }

    public record NovoConvite(@NotBlank @Email @Size(max = 120) String email, @NotBlank String perfil) {}
    public record Aceitar(@NotBlank @Pattern(regexp = "[A-Za-z0-9_-]{43}") String token,
                          @NotBlank @Size(max = 100) String nome,
                          @NotBlank @Size(min = 12, max = 72) String senha) {}
}
