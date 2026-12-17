package br.com.obra360.infrastructure.web.controller;

import br.com.obra360.application.usecase.AbrirGarantiaPosVenda;
import br.com.obra360.application.usecase.CadastrarUnidadeImobiliaria;
import br.com.obra360.application.usecase.ListarGarantiasPosVenda;
import br.com.obra360.application.usecase.ListarUnidadesImobiliarias;
import br.com.obra360.application.port.out.CurrentTenantPort;
import br.com.obra360.infrastructure.web.dto.GarantiaPosVendaResponse;
import br.com.obra360.infrastructure.web.dto.NovaGarantiaPosVendaRequest;
import br.com.obra360.infrastructure.web.dto.NovaUnidadeImobiliariaRequest;
import br.com.obra360.infrastructure.web.dto.UnidadeImobiliariaResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class UnidadeImobiliariaController {

    private final CadastrarUnidadeImobiliaria cadastrarUnidade;
    private final AbrirGarantiaPosVenda abrirGarantia;
    private final ListarGarantiasPosVenda listarGarantias;
    private final ListarUnidadesImobiliarias listarUnidades;
    private final CurrentTenantPort currentTenant;

    @PostMapping("/unidades-imobiliarias")
    public ResponseEntity<UnidadeImobiliariaResponse> cadastrarUnidade(@Valid @RequestBody NovaUnidadeImobiliariaRequest unidade) {
        UnidadeImobiliariaResponse salva = UnidadeImobiliariaResponse.from(
            cadastrarUnidade.executar(tenant(), unidade.toApplicationModel()));
        return ResponseEntity.status(HttpStatus.CREATED).body(salva);
    }

    @GetMapping("/unidades-imobiliarias/projeto/{projetoId}")
    public ResponseEntity<List<UnidadeImobiliariaResponse>> listarPorProjeto(@PathVariable Long projetoId) {
        List<UnidadeImobiliariaResponse> unidades = listarUnidades.executar(tenant(), projetoId).stream()
            .map(UnidadeImobiliariaResponse::from).toList();
        return ResponseEntity.ok(unidades);
    }

    @PostMapping("/garantias-pos-venda")
    public ResponseEntity<GarantiaPosVendaResponse> abrirChamadoGarantia(@Valid @RequestBody NovaGarantiaPosVendaRequest chamado) {
        GarantiaPosVendaResponse salvo = GarantiaPosVendaResponse.from(
            abrirGarantia.executar(tenant(), chamado.toApplicationModel()));
        return ResponseEntity.status(HttpStatus.CREATED).body(salvo);
    }

    @GetMapping("/garantias-pos-venda/unidade/{unidadeId}")
    public ResponseEntity<List<GarantiaPosVendaResponse>> listarGarantiasPorUnidade(@PathVariable Long unidadeId) {
        List<GarantiaPosVendaResponse> garantias = listarGarantias.executar(tenant(), unidadeId).stream()
            .map(GarantiaPosVendaResponse::from).toList();
        return ResponseEntity.ok(garantias);
    }

    private Long tenant() {
        Long tenant = currentTenant.currentTenantId();
        if (tenant == null) throw new org.springframework.web.server.ResponseStatusException(HttpStatus.UNAUTHORIZED);
        return tenant;
    }
}
