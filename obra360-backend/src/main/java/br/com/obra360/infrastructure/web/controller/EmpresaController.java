package br.com.obra360.infrastructure.web.controller;

import br.com.obra360.application.model.EmpresaRegistro;
import br.com.obra360.application.usecase.BuscarEmpresa;
import br.com.obra360.application.usecase.CadastrarEmpresa;
import br.com.obra360.application.usecase.ListarEmpresas;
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
    private final ListarEmpresas listarEmpresas;
    private final BuscarEmpresa buscarEmpresa;
    private final CadastrarEmpresa cadastrarEmpresa;

    @GetMapping
    public ResponseEntity<List<EmpresaRegistro>> listarTodas() {
        return ResponseEntity.ok(listarEmpresas.executar());
    }

    @GetMapping("/{id}")
    public ResponseEntity<EmpresaRegistro> buscarPorId(@PathVariable Long id) {
        return buscarEmpresa.executar(id).map(ResponseEntity::ok).orElseGet(() -> ResponseEntity.notFound().build());
    }

    @PostMapping
    public ResponseEntity<EmpresaRegistro> cadastrar(@Valid @RequestBody EmpresaRegistro empresa) {
        return ResponseEntity.status(HttpStatus.CREATED).body(cadastrarEmpresa.executar(empresa));
    }
}
