package br.com.obra360.infrastructure.web.controller;

import br.com.obra360.infrastructure.security.TenantContext;
import br.com.obra360.application.model.CredenciaisLogin;
import br.com.obra360.application.model.ResultadoLogin;
import br.com.obra360.application.usecase.AutenticarUsuario;
import br.com.obra360.application.usecase.RenovarSessao;
import br.com.obra360.application.model.NovaContaUsuario;
import br.com.obra360.application.model.UsuarioContaCriada;
import br.com.obra360.application.usecase.CriarContaUsuario;
import br.com.obra360.infrastructure.security.SessionRefreshService;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.Builder;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AutenticarUsuario autenticarUsuario;
    private final RenovarSessao renovarSessao;
    private final CriarContaUsuario criarContaUsuario;
    private final SessionRefreshService refreshSessions;

    @PostMapping("/login")
    public ResponseEntity<?> login(@Valid @RequestBody LoginRequest request, HttpServletRequest servletRequest,
                                   jakarta.servlet.http.HttpServletResponse servletResponse) {
        var resultado = autenticarUsuario.executar(new CredenciaisLogin(request.getEmail(), request.getSenha(),
            request.getPerfil(), servletRequest.getRemoteAddr()));
        if (resultado.status() == ResultadoLogin.Status.IP_BLOQUEADO) return ResponseEntity.status(429).build();
        if (resultado.status() != ResultadoLogin.Status.AUTENTICADO) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("detail", "Credenciais inválidas."));
        }
        var sessao = resultado.sessao();
        refreshSessions.writeCookie(servletRequest, servletResponse, sessao.refreshToken());
        return ResponseEntity.ok(LoginResponse.builder().token(sessao.token()).userId(sessao.userId())
            .empresaId(sessao.empresaId()).nome(sessao.nome()).email(sessao.email()).perfil(sessao.perfil()).build());
    }

    @PostMapping("/renovar")
    public ResponseEntity<?> renew(@CookieValue(name=SessionRefreshService.COOKIE_NAME, required=false) String refreshToken,
                                   HttpServletRequest request, jakarta.servlet.http.HttpServletResponse response) {
        var renewed = renovarSessao.executar(refreshToken);
        if (renewed.isEmpty()) {
            refreshSessions.clearCookie(request,response);
            throw new org.springframework.web.server.ResponseStatusException(HttpStatus.UNAUTHORIZED,
                "Sessão expirada. Entre novamente.");
        }
        refreshSessions.writeCookie(request,response,renewed.get().refreshToken());
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(Map.of("token",renewed.get().accessToken()));
    }

    @PostMapping("/cadastrar")
    public ResponseEntity<UsuarioContaCriada> cadastrar(@Valid @RequestBody CreateUserRequest request) {
        long actorId = Long.parseLong(org.springframework.security.core.context.SecurityContextHolder.getContext()
            .getAuthentication().getName());
        var created = criarContaUsuario.executar(TenantContext.getCurrentTenant(), actorId,
            new NovaContaUsuario(request.nome(), request.email(), request.senhaHash(), request.perfil(), request.ativo()));
        if (created.isEmpty()) return ResponseEntity.badRequest().build();
        return ResponseEntity.status(HttpStatus.CREATED).body(created.get());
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
