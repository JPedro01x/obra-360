package br.com.obra360.infrastructure.persistence.adapter;

import br.com.obra360.application.model.EmpresaCadastro;
import br.com.obra360.application.port.out.EmpresaCadastroPort;
import br.com.obra360.domain.entity.EmpresaEntity;
import br.com.obra360.domain.repository.EmpresaRepository;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Repository;

@Repository
public class EmpresaCadastroJpaAdapter implements EmpresaCadastroPort {
    private final EmpresaRepository repository;

    public EmpresaCadastroJpaAdapter(EmpresaRepository repository) {
        this.repository = repository;
    }

    @Override
    public List<EmpresaCadastro> listar() {
        return repository.findAll().stream().map(EmpresaCadastroJpaAdapter::toModel).toList();
    }

    @Override
    public Optional<EmpresaCadastro> buscar(long id) {
        return repository.findById(id).map(EmpresaCadastroJpaAdapter::toModel);
    }

    @Override
    public EmpresaCadastro cadastrar(EmpresaCadastro cadastro) {
        var empresa = EmpresaEntity.builder().id(cadastro.id()).cnpj(cadastro.cnpj())
            .razaoSocial(cadastro.razaoSocial()).nomeFantasia(cadastro.nomeFantasia())
            .ambienteDados(cadastro.ambienteDados() == null ? "OPERACAO" : cadastro.ambienteDados())
            .dataCriacao(cadastro.dataCriacao()).build();
        return toModel(repository.save(empresa));
    }

    private static EmpresaCadastro toModel(EmpresaEntity empresa) {
        return new EmpresaCadastro(empresa.getId(), empresa.getCnpj(), empresa.getRazaoSocial(),
            empresa.getNomeFantasia(), empresa.getAmbienteDados(), empresa.getDataCriacao());
    }
}
