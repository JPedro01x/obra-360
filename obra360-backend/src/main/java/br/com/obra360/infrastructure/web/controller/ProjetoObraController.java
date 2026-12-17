package br.com.obra360.infrastructure.web.controller;

import br.com.obra360.application.model.ProjetoObra;
import br.com.obra360.application.usecase.BuscarProjetoObra;
import br.com.obra360.application.usecase.CadastrarProjetoObra;
import br.com.obra360.application.usecase.ListarProjetosObra;
import br.com.obra360.application.usecase.ListarProjetosObraPorEmpresa;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/projetos")
@RequiredArgsConstructor
@PreAuthorize("denyAll()")
public class ProjetoObraController {

    private final ListarProjetosObra listarProjetosObra;
    private final ListarProjetosObraPorEmpresa listarProjetosObraPorEmpresa;
    private final BuscarProjetoObra buscarProjetoObra;
    private final CadastrarProjetoObra cadastrarProjetoObra;

    @GetMapping
    public ResponseEntity<List<ProjetoObra>> listarTodos() {
        return ResponseEntity.ok(listarProjetosObra.executar());
    }

    @GetMapping("/empresa/{empresaId}")
    public ResponseEntity<List<ProjetoObra>> listarPorEmpresa(@PathVariable Long empresaId) {
        return ResponseEntity.ok(listarProjetosObraPorEmpresa.executar(empresaId));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ProjetoObra> buscarPorId(@PathVariable Long id) {
        return buscarProjetoObra.executar(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @PostMapping
    public ResponseEntity<ProjetoObra> cadastrar(@Valid @RequestBody ProjetoObra projeto) {
        ProjetoObra salvo = cadastrarProjetoObra.executar(projeto);
        return ResponseEntity.status(HttpStatus.CREATED).body(salvo);
    }
}
