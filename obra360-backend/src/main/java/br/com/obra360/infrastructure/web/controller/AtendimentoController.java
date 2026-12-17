package br.com.obra360.infrastructure.web.controller;

import br.com.obra360.application.usecase.GerenciarAtendimento;
import br.com.obra360.infrastructure.web.dto.AtendimentoPageResponse;
import br.com.obra360.infrastructure.web.dto.AtendimentoResponse;
import br.com.obra360.infrastructure.web.dto.NovaSolicitacaoAtendimentoRequest;
import br.com.obra360.infrastructure.web.dto.RespostaAtendimentoRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.HttpStatus;
import java.util.List;

@RestController @RequestMapping("/api/v1/workspace/atendimento")
@RequiredArgsConstructor @PreAuthorize("isAuthenticated()")
public class AtendimentoController {
    private final GerenciarAtendimento service;
    @GetMapping public List<AtendimentoResponse> list() {
        return service.listar().stream().map(AtendimentoResponse::from).toList();
    }
    @GetMapping("/pagina") public AtendimentoPageResponse page(
        @RequestParam(defaultValue="0") int page, @RequestParam(defaultValue="20") int size,
        @RequestParam(required=false) String status, @RequestParam(required=false) String categoria) {
        var result = service.listarPagina(page,size,status,categoria);
        return AtendimentoPageResponse.from(result.items(), result.total(), result.page(), result.size());
    }
    @PostMapping @ResponseStatus(HttpStatus.CREATED)
    public AtendimentoResponse create(@Valid @RequestBody NovaSolicitacaoAtendimentoRequest r) {
        return AtendimentoResponse.from(service.criar(r.toApplicationModel()));
    }
    @PatchMapping("/{id}") @PreAuthorize("hasRole('SUPER_ADMIN')")
    public AtendimentoResponse update(@PathVariable Long id,@Valid @RequestBody RespostaAtendimentoRequest r) {
        return AtendimentoResponse.from(service.responder(id,r.toApplicationModel()));
    }
}
