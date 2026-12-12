package br.com.obra360.application.usecase;

import br.com.obra360.application.model.EmpresaCadastro;
import br.com.obra360.application.port.out.EmpresaCadastroPort;
import java.util.List;
import java.util.Optional;

public record ConsultarECadastrarEmpresas(EmpresaCadastroPort empresas) {
    public List<EmpresaCadastro> listar() {
        return empresas.listar();
    }

    public Optional<EmpresaCadastro> buscar(long id) {
        return empresas.buscar(id);
    }

    public EmpresaCadastro cadastrar(EmpresaCadastro cadastro) {
        return empresas.cadastrar(cadastro);
    }
}
