package br.com.obra360.infrastructure.web.controller;

import br.com.obra360.application.model.EmpresaCadastro;
import br.com.obra360.application.usecase.ConsultarECadastrarEmpresas;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/empresas")
@RequiredArgsConstructor
@PreAuthorize("denyAll()")
public class EmpresaController {

    private final ConsultarECadastrarEmpresas empresas;

    @GetMapping
    public ResponseEntity<List<EmpresaCadastro>> listarTodas() {
        return ResponseEntity.ok(empresas.listar());
    }

    @GetMapping("/{id}")
    public ResponseEntity<EmpresaCadastro> buscarPorId(@PathVariable Long id) {
        return empresas.buscar(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @PostMapping
    public ResponseEntity<EmpresaCadastro> cadastrar(@Valid @RequestBody EmpresaCadastro empresa) {
        EmpresaCadastro salva = empresas.cadastrar(empresa);
        return ResponseEntity.status(HttpStatus.CREATED).body(salva);
    }
}
