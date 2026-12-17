package br.com.obra360.application.usecase;

import br.com.obra360.application.model.EmpresaRegistro;
import br.com.obra360.application.port.out.EmpresasPort;
import java.util.List;
import java.util.Objects;

public final class ListarEmpresas {
    private final EmpresasPort empresas;
    public ListarEmpresas(EmpresasPort empresas) { this.empresas = Objects.requireNonNull(empresas); }
    public List<EmpresaRegistro> executar() { return empresas.listar(); }
}
