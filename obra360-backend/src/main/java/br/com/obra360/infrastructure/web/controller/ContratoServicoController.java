package br.com.obra360.infrastructure.web.controller;

import br.com.obra360.application.model.ContratoServicoResumo;
import br.com.obra360.application.model.NovoContratoServico;
import br.com.obra360.application.usecase.GerenciarContratosServico;
import br.com.obra360.infrastructure.security.TenantContext;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/contratos")
@RequiredArgsConstructor
@PreAuthorize("denyAll()")
public class ContratoServicoController {

    private final GerenciarContratosServico contratos;

    @GetMapping
    public ResponseEntity<List<ContratoServicoResumo>> listarTodos() {
        return ResponseEntity.ok(contratos.listarTodos(tenant()));
    }

    @GetMapping("/projeto/{projetoId}")
    public ResponseEntity<List<ContratoServicoResumo>> listarPorProjeto(@PathVariable Long projetoId) {
        return ResponseEntity.ok(contratos.listarPorProjeto(tenant(), projetoId));
    }

    @PostMapping
    public ResponseEntity<ContratoServicoResumo> cadastrar(@Valid @RequestBody NovoContratoServico contrato) {
        ContratoServicoResumo salvo;
        try { salvo = contratos.cadastrar(tenant(), contrato); }
        catch (IllegalArgumentException ex) { throw new org.springframework.web.server.ResponseStatusException(HttpStatus.BAD_REQUEST, ex.getMessage()); }
        return ResponseEntity.status(HttpStatus.CREATED).body(salvo);
    }

    private long tenant() {
        Long id = TenantContext.getCurrentTenant();
        if (id == null) throw new org.springframework.web.server.ResponseStatusException(HttpStatus.UNAUTHORIZED);
        return id;
    }
}
