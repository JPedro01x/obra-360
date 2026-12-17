package br.com.obra360.infrastructure.web.controller;

import br.com.obra360.application.model.SessaoUsuarioResumo;
import br.com.obra360.application.usecase.GerenciarSessoes;
import br.com.obra360.infrastructure.security.JwtService;
import br.com.obra360.infrastructure.security.SessionRefreshService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@RestController
@RequestMapping("/api/v1/workspace/minhas-sessoes")
@RequiredArgsConstructor
@PreAuthorize("isAuthenticated()")
public class SessoesController {
    private final GerenciarSessoes gerenciarSessoes;
    private final JwtService jwt;
    private final SessionRefreshService refreshSessions;

    @GetMapping
    public List<SessaoUsuarioResumo> list(Authentication authentication, HttpServletRequest request) {
        long usuarioId = Long.parseLong(authentication.getName());
        String sessaoAtualId = jwt.sessionId(bearerToken(request));
        return gerenciarSessoes.listar(usuarioId, sessaoAtualId);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void revoke(@PathVariable String id, Authentication authentication) {
        if (!gerenciarSessoes.revogar(Long.parseLong(authentication.getName()), id)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
    }

    @PostMapping("/sair")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void logout(Authentication authentication, HttpServletRequest request, HttpServletResponse response) {
        String sessaoAtualId = jwt.sessionId(bearerToken(request));
        if (!gerenciarSessoes.encerrar(Long.parseLong(authentication.getName()), sessaoAtualId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
        refreshSessions.clearCookie(request, response);
    }

    @DeleteMapping
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void revokeAll(Authentication authentication) {
        gerenciarSessoes.revogarTodas(Long.parseLong(authentication.getName()));
    }

    private String bearerToken(HttpServletRequest request) {
        String authorization = request.getHeader("Authorization");
        if (authorization == null || !authorization.startsWith("Bearer ")) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        }
        return authorization.substring(7);
    }
}
