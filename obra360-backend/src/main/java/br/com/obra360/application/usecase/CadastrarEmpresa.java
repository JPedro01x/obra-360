package br.com.obra360.application.usecase;

import br.com.obra360.application.model.EmpresaRegistro;
import br.com.obra360.application.port.out.EmpresasPort;
import java.util.Objects;

public final class CadastrarEmpresa {
    private final EmpresasPort empresas;
    public CadastrarEmpresa(EmpresasPort empresas) { this.empresas = Objects.requireNonNull(empresas); }
    public EmpresaRegistro executar(EmpresaRegistro empresa) { return empresas.salvar(Objects.requireNonNull(empresa)); }
}
