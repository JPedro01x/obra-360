package br.com.obra360.infrastructure.web.controller;

import br.com.obra360.application.usecase.GerenciarSessoesAcesso;
import br.com.obra360.infrastructure.security.JwtService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/workspace/minhas-sessoes")
@RequiredArgsConstructor
@PreAuthorize("isAuthenticated()")
public class SessoesController {
    private final GerenciarSessoesAcesso sessions;
    private final JwtService jwt;

    @GetMapping
    public List<GerenciarSessoesAcesso.SessaoVisivel> list(Authentication auth, HttpServletRequest request) {
        return sessions.listar(usuarioId(auth), sessionId(request));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void revoke(@PathVariable String id, Authentication auth) {
        sessions.revogar(usuarioId(auth), id);
    }

    @PostMapping("/sair")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void logout(Authentication auth, HttpServletRequest request) {
        sessions.revogar(usuarioId(auth), sessionId(request));
    }

    @DeleteMapping
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void revokeAll(Authentication auth) {
        sessions.revogarTodas(usuarioId(auth));
    }

    private Long usuarioId(Authentication auth) {
        return Long.valueOf(auth.getName());
    }

    private String sessionId(HttpServletRequest request) {
        String authorization = request.getHeader("Authorization");
        return authorization != null && authorization.startsWith("Bearer ")
                ? jwt.sessionId(authorization.substring(7)) : "";
    }
}
