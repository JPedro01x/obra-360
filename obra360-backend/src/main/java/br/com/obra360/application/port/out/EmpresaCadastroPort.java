package br.com.obra360.application.port.out;

import br.com.obra360.application.model.EmpresaCadastro;
import java.util.List;
import java.util.Optional;

public interface EmpresaCadastroPort {
    List<EmpresaCadastro> listar();
    Optional<EmpresaCadastro> buscar(long id);
    EmpresaCadastro cadastrar(EmpresaCadastro cadastro);
}
