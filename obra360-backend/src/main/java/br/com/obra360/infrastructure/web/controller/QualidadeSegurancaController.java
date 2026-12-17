package br.com.obra360.infrastructure.web.controller;

import br.com.obra360.application.model.OcorrenciaQualidade;
import br.com.obra360.application.usecase.AtualizarStatusOcorrenciaQualidade;
import br.com.obra360.application.usecase.ListarOcorrenciasQualidade;
import br.com.obra360.application.usecase.RegistrarOcorrenciaQualidade;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/qualidade-seguranca")
@PreAuthorize("denyAll()")
public class QualidadeSegurancaController {
    private final RegistrarOcorrenciaQualidade registrarOcorrencia;
    private final ListarOcorrenciasQualidade listarOcorrencias;
    private final AtualizarStatusOcorrenciaQualidade atualizarStatus;

    public QualidadeSegurancaController(RegistrarOcorrenciaQualidade registrarOcorrencia,
        ListarOcorrenciasQualidade listarOcorrencias, AtualizarStatusOcorrenciaQualidade atualizarStatus) {
        this.registrarOcorrencia = registrarOcorrencia;
        this.listarOcorrencias = listarOcorrencias;
        this.atualizarStatus = atualizarStatus;
    }

    @PostMapping("/ocorrencias")
    public ResponseEntity<OcorrenciaQualidade> registrarOcorrencia(@Valid @RequestBody OcorrenciaQualidade ocorrencia) {
        return ResponseEntity.status(HttpStatus.CREATED).body(registrarOcorrencia.executar(ocorrencia));
    }

    @GetMapping("/ocorrencias/projeto/{projetoId}")
    public ResponseEntity<List<OcorrenciaQualidade>> listarPorProjeto(@PathVariable Long projetoId) {
        return ResponseEntity.ok(listarOcorrencias.executar(projetoId));
    }

    @PatchMapping("/ocorrencias/{id}/status")
    public ResponseEntity<OcorrenciaQualidade> atualizarStatus(@PathVariable Long id,
        @RequestBody Map<String, String> payload) {
        return ResponseEntity.ok(atualizarStatus.executar(id, payload.get("statusPlanoAcao")));
    }
}
