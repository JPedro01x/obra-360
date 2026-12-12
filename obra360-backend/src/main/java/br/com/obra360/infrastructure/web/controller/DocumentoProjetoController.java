package br.com.obra360.infrastructure.web.controller;

import br.com.obra360.application.model.DocumentoProjeto;
import br.com.obra360.application.usecase.DocumentoCatalogo;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/documentos")
@RequiredArgsConstructor
@PreAuthorize("denyAll()")
public class DocumentoProjetoController {

    private final DocumentoCatalogo catalogo;

    @GetMapping
    public ResponseEntity<List<DocumentoProjeto>> listarTodos() {
        return ResponseEntity.ok(catalogo.listar());
    }

    @GetMapping("/projeto/{projetoId}")
    public ResponseEntity<List<DocumentoProjeto>> listarPorProjeto(@PathVariable Long projetoId) {
        return ResponseEntity.ok(catalogo.listarPorProjeto(projetoId));
    }

    @PostMapping
    public ResponseEntity<DocumentoProjeto> cadastrar(@Valid @RequestBody DocumentoProjeto documento) {
        DocumentoProjeto salvo = catalogo.cadastrar(documento);
        return ResponseEntity.status(HttpStatus.CREATED).body(salvo);
    }
}
