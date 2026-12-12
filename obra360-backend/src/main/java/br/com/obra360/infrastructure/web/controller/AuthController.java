package br.com.obra360.infrastructure.web.controller;

import br.com.obra360.application.usecase.CadastrarUsuario;
import br.com.obra360.application.usecase.AutenticarUsuario;
import br.com.obra360.infrastructure.security.TenantContext;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.Builder;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AutenticarUsuario autenticarUsuario;
    private final CadastrarUsuario cadastrarUsuario;

    @PostMapping("/login")
    public ResponseEntity<?> login(@Valid @RequestBody LoginRequest request, HttpServletRequest servletRequest) {
        var resultado = autenticarUsuario.executar(request.getEmail(), request.getSenha(),
            request.getPerfil(), servletRequest.getRemoteAddr());
        return switch (resultado.status()) {
            case IP_BLOQUEADO -> ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS).build();
            case CREDENCIAIS_INVALIDAS -> ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                .body(Map.of("detail", "Credenciais inválidas."));
            case AUTENTICADO -> {
                var conta = resultado.conta();
                yield ResponseEntity.ok(LoginResponse.builder().token(resultado.token()).userId(conta.id())
                    .empresaId(conta.empresaId()).nome(conta.nome()).email(conta.email()).perfil(conta.perfil()).build());
            }
        };
    }

    @PostMapping("/cadastrar")
    public ResponseEntity<?> cadastrar(@Valid @RequestBody CreateUserRequest request, Authentication actor) {
        var usuario = cadastrarUsuario.executar(TenantContext.getCurrentTenant(), Long.valueOf(actor.getName()),
            request.nome(), request.email(), request.senhaHash(), request.perfil(), request.ativo());
        return usuario.isEmpty() ? ResponseEntity.badRequest().build()
            : ResponseEntity.status(HttpStatus.CREATED).body(usuario.get());
    }

    @Data
    public static class LoginRequest {
        @NotBlank @Email
        private String email;
        @NotBlank
        @jakarta.validation.constraints.Size(max=200)
        private String senha;
        @jakarta.validation.constraints.Size(max=30)
        private String perfil;
    }

    public record CreateUserRequest(
        @NotBlank @jakarta.validation.constraints.Size(max=100) String nome,
        @NotBlank @Email @jakarta.validation.constraints.Size(max=120) String email,
        @NotBlank @jakarta.validation.constraints.Size(min=12,max=72) String senhaHash,
        @NotBlank @jakarta.validation.constraints.Size(max=30) String perfil,Boolean ativo) {}

    @Data
    @Builder
    public static class LoginResponse {
        private String token;
        private Long userId;
        private Long empresaId;
        private String nome;
        private String email;
        private String perfil;
    }
}
