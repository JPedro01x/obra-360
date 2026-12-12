package br.com.obra360.infrastructure.web.controller;

import br.com.obra360.application.service.EstoqueService;
import br.com.obra360.application.port.out.EntradaEstoqueLegadaPort.Entrada;
import br.com.obra360.application.port.out.EntradaEstoqueLegadaPort.Movimentacao;
import br.com.obra360.infrastructure.security.TenantContext;
import br.com.obra360.infrastructure.web.dto.EntradaNfeDTO;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/estoque")
@PreAuthorize("denyAll()")
public class EstoqueController {

    private final EstoqueService estoqueService;

    public EstoqueController(EstoqueService estoqueService) {
        this.estoqueService = estoqueService;
    }

    @PostMapping("/movimentacao/nfe")
    public ResponseEntity<Movimentacao> registrarEntradaNfe(
            @Valid @RequestBody EntradaNfeDTO dto,
            @RequestHeader(value = "X-Usuario-ID", defaultValue = "1") Long usuarioId) {

        Movimentacao movimentacao = estoqueService.processarEntradaNfe(TenantContext.getCurrentTenant(),
            new Entrada(dto.sku(), dto.chaveNfe44Digitos(), dto.quantidade(), dto.valorTotal()), usuarioId);
        return ResponseEntity.status(HttpStatus.CREATED).body(movimentacao);
    }
}
