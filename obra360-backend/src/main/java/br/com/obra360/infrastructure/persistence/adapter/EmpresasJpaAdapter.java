package br.com.obra360.infrastructure.persistence.adapter;

import br.com.obra360.application.model.EmpresaRegistro;
import br.com.obra360.application.port.out.EmpresasPort;
import br.com.obra360.domain.entity.EmpresaEntity;
import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;
import java.util.Optional;

@Repository
public class EmpresasJpaAdapter implements EmpresasPort {
    private final EntityManager entityManager;
    public EmpresasJpaAdapter(EntityManager entityManager) { this.entityManager = entityManager; }

    @Override @Transactional(readOnly = true)
    public List<EmpresaRegistro> listar() {
        return entityManager.createQuery("select e from EmpresaEntity e", EmpresaEntity.class).getResultList()
            .stream().map(EmpresasJpaAdapter::toRegistro).toList();
    }

    @Override @Transactional(readOnly = true)
    public Optional<EmpresaRegistro> buscar(long id) {
        return Optional.ofNullable(entityManager.find(EmpresaEntity.class, id)).map(EmpresasJpaAdapter::toRegistro);
    }

    @Override @Transactional
    public EmpresaRegistro salvar(EmpresaRegistro registro) {
        EmpresaEntity entity = EmpresaEntity.builder().id(registro.id()).cnpj(registro.cnpj())
            .razaoSocial(registro.razaoSocial()).nomeFantasia(registro.nomeFantasia())
            .ambienteDados(registro.ambienteDados()).dataCriacao(registro.dataCriacao()).build();
        if (registro.id() == null) { entityManager.persist(entity); entityManager.flush(); }
        else { entity = entityManager.merge(entity); entityManager.flush(); }
        return toRegistro(entity);
    }

    private static EmpresaRegistro toRegistro(EmpresaEntity entity) {
        return new EmpresaRegistro(entity.getId(), entity.getCnpj(), entity.getRazaoSocial(), entity.getNomeFantasia(),
            entity.getAmbienteDados(), entity.getDataCriacao());
    }
}
