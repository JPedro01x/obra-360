package br.com.obra360.infrastructure.persistence.adapter;

import br.com.obra360.application.model.ProjetoObra;
import br.com.obra360.application.port.out.ProjetosObraPort;
import br.com.obra360.domain.entity.ProjetoObraEntity;
import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;
import java.util.Optional;

@Repository
public class ProjetosObraJpaAdapter implements ProjetosObraPort {
    private final EntityManager entityManager;
    public ProjetosObraJpaAdapter(EntityManager entityManager) { this.entityManager = entityManager; }

    @Override @Transactional(readOnly = true)
    public List<ProjetoObra> listarTodos() {
        return entityManager.createQuery("select p from ProjetoObraEntity p", ProjetoObraEntity.class)
            .getResultList().stream().map(ProjetosObraJpaAdapter::toModel).toList();
    }

    @Override @Transactional(readOnly = true)
    public List<ProjetoObra> listarPorEmpresa(long empresaId) {
        return entityManager.createQuery("select p from ProjetoObraEntity p where p.empresaId = :empresaId", ProjetoObraEntity.class)
            .setParameter("empresaId", empresaId).getResultList().stream().map(ProjetosObraJpaAdapter::toModel).toList();
    }

    @Override @Transactional(readOnly = true)
    public Optional<ProjetoObra> buscar(long id) {
        return Optional.ofNullable(entityManager.find(ProjetoObraEntity.class, id)).map(ProjetosObraJpaAdapter::toModel);
    }

    @Override @Transactional
    public ProjetoObra salvar(ProjetoObra projeto) {
        ProjetoObraEntity entity = toEntity(projeto);
        if (entity.getId() == null) { entityManager.persist(entity); entityManager.flush(); }
        else { entity = entityManager.merge(entity); entityManager.flush(); }
        return toModel(entity);
    }

    private static ProjetoObra toModel(ProjetoObraEntity entity) {
        return new ProjetoObra(entity.getId(), entity.getEmpresaId(), entity.getEngenheiroResponsavelId(), entity.getNome(),
            entity.getVgvEstimado(), entity.getAreaTotalM2(), entity.getDataInicio(), entity.getDataPrevisaoFim(),
            entity.getDataCriacao(), entity.isArquivado());
    }

    private static ProjetoObraEntity toEntity(ProjetoObra model) {
        return ProjetoObraEntity.builder().id(model.id()).empresaId(model.empresaId())
            .engenheiroResponsavelId(model.engenheiroResponsavelId()).nome(model.nome()).vgvEstimado(model.vgvEstimado())
            .areaTotalM2(model.areaTotalM2()).dataInicio(model.dataInicio()).dataPrevisaoFim(model.dataPrevisaoFim())
            .dataCriacao(model.dataCriacao()).arquivado(model.arquivado()).build();
    }
}
