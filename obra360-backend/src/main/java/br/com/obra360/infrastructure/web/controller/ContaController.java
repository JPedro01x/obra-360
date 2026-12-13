package br.com.obra360.infrastructure.web.controller;

import br.com.obra360.application.port.out.ContaPort;
import br.com.obra360.application.usecase.GerenciarConta;
import br.com.obra360.infrastructure.security.TenantContext;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/workspace")
@RequiredArgsConstructor
public class ContaController {
    private final GerenciarConta conta;

    @PutMapping("/minha-senha")
    @PreAuthorize("isAuthenticated()")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void changePassword(@Valid @RequestBody PasswordRequest request, Authentication authentication) {
        conta.alterarSenha(Long.valueOf(authentication.getName()), request.senhaAtual(), request.novaSenha());
    }

    @PatchMapping("/usuarios/{id}")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public ContaPort.Usuario update(@PathVariable Long id, @Valid @RequestBody UserUpdate request,
                                    Authentication authentication) {
        return conta.atualizarUsuario(TenantContext.getCurrentTenant(), id, Long.valueOf(authentication.getName()),
                request.nome(), request.email(), request.perfil(), request.ativo(), request.novaSenha(),
                request.googleLoginAutorizado());
    }

    public record PasswordRequest(@NotBlank @Size(max = 200) String senhaAtual,
                                  @NotBlank @Size(min = 12, max = 72) String novaSenha) {}
    public record UserUpdate(@NotBlank @Size(max = 100) String nome,
                             @NotBlank @Email @Size(max = 120) String email,
                             @NotBlank String perfil, @NotNull Boolean ativo,
                             @Size(max = 72) String novaSenha, Boolean googleLoginAutorizado) {}
}
