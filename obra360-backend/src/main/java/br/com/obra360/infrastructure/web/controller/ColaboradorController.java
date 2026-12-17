package br.com.obra360.infrastructure.web.controller;

import br.com.obra360.application.model.PortalColaborador;
import br.com.obra360.application.usecase.ConsultarPortalColaborador;
import br.com.obra360.infrastructure.security.TenantContext;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@RestController
@RequestMapping("/api/v1/workspace/colaborador")
@RequiredArgsConstructor
@PreAuthorize("isAuthenticated()")
public class ColaboradorController {
    private final ConsultarPortalColaborador consultarPortalColaborador;

    @GetMapping
    public PortalColaborador.Perfil profile(Authentication auth) {
        return consultarPortalColaborador.perfil(usuarioId(auth), empresaId())
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Cadastro funcional ativo não encontrado para esta conta."));
    }

    @GetMapping("/ponto")
    public PortalColaborador.PaginaPonto attendance(@RequestParam(defaultValue = "0") int page, Authentication auth) {
        if (page < 0 || page > 100_000) throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        return consultarPortalColaborador.ponto(usuarioId(auth), empresaId(), page)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Cadastro funcional ativo não encontrado para esta conta."));
    }

    @GetMapping("/folhas")
    public List<PortalColaborador.FolhaResumo> payrolls(Authentication auth) {
        return consultarPortalColaborador.folhas(usuarioId(auth), empresaId())
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Cadastro funcional ativo não encontrado para esta conta."));
    }

    @GetMapping("/folhas/{id}")
    public PortalColaborador.Demonstrativo statement(@PathVariable Long id, Authentication auth) {
        if (id == null || id < 1) throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        return consultarPortalColaborador.demonstrativo(usuarioId(auth), empresaId(), id)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }

    private long usuarioId(Authentication auth) {
        return Long.parseLong(auth.getName());
    }

    private long empresaId() {
        Long tenant = TenantContext.getCurrentTenant();
        if (tenant == null) throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        return tenant;
    }
}
