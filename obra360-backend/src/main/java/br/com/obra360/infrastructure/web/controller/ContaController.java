package br.com.obra360.infrastructure.web.controller;

import br.com.obra360.application.model.AtualizacaoContaUsuario;
import br.com.obra360.application.model.UsuarioContaAtualizado;
import br.com.obra360.application.usecase.AlterarSenha;
import br.com.obra360.application.usecase.AtualizarUsuarioConta;
import br.com.obra360.infrastructure.security.TenantContext;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController @RequestMapping("/api/v1/workspace") @RequiredArgsConstructor
public class ContaController {
    private final AlterarSenha alterarSenha;
    private final AtualizarUsuarioConta atualizarUsuarioConta;
    @PutMapping("/minha-senha") @PreAuthorize("isAuthenticated()") @ResponseStatus(HttpStatus.NO_CONTENT)
    public void changePassword(@Valid @RequestBody PasswordRequest r,Authentication a) {
        alterarSenha.executar(Long.valueOf(a.getName()), r.senhaAtual(), r.novaSenha());
    }
    @PatchMapping("/usuarios/{id}") @PreAuthorize("hasRole('SUPER_ADMIN')")
    public UsuarioContaAtualizado update(@PathVariable Long id,@Valid @RequestBody UserUpdate r,Authentication a) {
        return atualizarUsuarioConta.executar(TenantContext.getCurrentTenant(), Long.valueOf(a.getName()), id,
            new AtualizacaoContaUsuario(r.nome(), r.email(), r.perfil(), r.ativo(), r.novaSenha(), r.googleLoginAutorizado()));
    }
    public record PasswordRequest(@NotBlank @Size(max=200) String senhaAtual,@NotBlank @Size(min=12,max=72) String novaSenha) {}
    public record UserUpdate(@NotBlank @Size(max=100) String nome,@NotBlank @Email @Size(max=120) String email,@NotBlank String perfil,@NotNull Boolean ativo,@Size(max=72) String novaSenha,Boolean googleLoginAutorizado) {}
}
