package br.com.obra360.application.usecase;

import br.com.obra360.application.model.EmpresaRegistro;
import br.com.obra360.application.port.out.EmpresasPort;
import java.util.Objects;
import java.util.Optional;

public final class BuscarEmpresa {
    private final EmpresasPort empresas;
    public BuscarEmpresa(EmpresasPort empresas) { this.empresas = Objects.requireNonNull(empresas); }
    public Optional<EmpresaRegistro> executar(Long id) { return id == null ? Optional.empty() : empresas.buscar(id); }
}
