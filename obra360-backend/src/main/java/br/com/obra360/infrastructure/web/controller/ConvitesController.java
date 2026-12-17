package br.com.obra360.infrastructure.web.controller;

import br.com.obra360.application.model.ConviteCriado;
import br.com.obra360.application.model.ConviteResumo;
import br.com.obra360.application.usecase.AceitarConvite;
import br.com.obra360.application.usecase.CriarConvite;
import br.com.obra360.application.usecase.ListarConvites;
import br.com.obra360.application.usecase.RevogarConvite;
import br.com.obra360.infrastructure.security.TenantContext;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class ConvitesController {
    private final ListarConvites listarConvites;
    private final CriarConvite criarConvite;
    private final RevogarConvite revogarConvite;
    private final AceitarConvite aceitarConvite;

    @GetMapping("/workspace/convites")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public List<ConviteResumo> list() {
        return listarConvites.executar(tenant());
    }

    @PostMapping("/workspace/convites")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public ResponseEntity<Map<String, String>> create(@Valid @RequestBody NovoConvite request, Authentication actor) {
        try {
            ConviteCriado created = criarConvite.executar(tenant(), request.email(), request.perfil(), actorId(actor));
            return ResponseEntity.status(HttpStatus.CREATED).cacheControl(CacheControl.noStore())
                .body(Map.of("id", created.id(), "token", created.token()));
        } catch (IllegalArgumentException invalid) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, invalid.getMessage());
        }
    }

    @DeleteMapping("/workspace/convites/{id}")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void revoke(@PathVariable String id, Authentication actor) {
        try { revogarConvite.executar(tenant(), id, actorId(actor)); }
        catch (IllegalArgumentException invalid) { throw new ResponseStatusException(HttpStatus.BAD_REQUEST, invalid.getMessage()); }
    }

    @PostMapping("/auth/aceitar-convite")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void accept(@Valid @RequestBody Aceitar request) {
        try { aceitarConvite.executar(request.token(), request.nome(), request.senha()); }
        catch (IllegalArgumentException invalid) { throw new ResponseStatusException(HttpStatus.BAD_REQUEST, invalid.getMessage()); }
    }

    private Long tenant() {
        Long tenant = TenantContext.getCurrentTenant();
        if (tenant == null) throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        return tenant;
    }
    private static Long actorId(Authentication actor) {
        try { return Long.valueOf(actor.getName()); }
        catch (RuntimeException invalid) { throw new ResponseStatusException(HttpStatus.UNAUTHORIZED); }
    }

    public record NovoConvite(@NotBlank @Email @Size(max = 120) String email, @NotBlank String perfil) {}
    public record Aceitar(@NotBlank @Pattern(regexp = "[A-Za-z0-9_-]{43}") String token,
        @NotBlank @Size(max = 100) String nome, @NotBlank @Size(min = 12, max = 72) String senha) {}
}
