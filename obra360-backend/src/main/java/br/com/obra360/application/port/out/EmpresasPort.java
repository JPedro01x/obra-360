package br.com.obra360.application.port.out;

import br.com.obra360.application.model.EmpresaRegistro;
import java.util.List;
import java.util.Optional;

public interface EmpresasPort {
    List<EmpresaRegistro> listar();
    Optional<EmpresaRegistro> buscar(long id);
    EmpresaRegistro salvar(EmpresaRegistro empresa);
}
