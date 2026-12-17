package br.com.obra360.infrastructure.persistence.adapter;

import br.com.obra360.application.model.ContratoServicoResumo;
import br.com.obra360.application.model.NovoContratoServico;
import br.com.obra360.application.port.out.ContratoServicoPort;
import br.com.obra360.domain.entity.ContratoServicoEntity;
import jakarta.persistence.EntityManager;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import java.util.List;

@Repository
public class ContratoServicoJpaAdapter implements ContratoServicoPort {
    private final EntityManager entityManager;
    public ContratoServicoJpaAdapter(EntityManager entityManager) { this.entityManager = entityManager; }

    @Override @Transactional(readOnly = true)
    public List<ContratoServicoResumo> listarTodos(long empresaId) {
        return entityManager.createQuery("select c from ContratoServicoEntity c where c.empresaId=:empresa order by c.dataInicio desc,c.id desc",
                ContratoServicoEntity.class).setParameter("empresa", empresaId).setMaxResults(1000).getResultList()
            .stream().map(ContratoServicoJpaAdapter::toResumo).toList();
    }

    @Override @Transactional(readOnly = true)
    public List<ContratoServicoResumo> listarPorProjeto(long empresaId, long projetoId) {
        boolean owns = !entityManager.createQuery("select p.id from ProjetoObraEntity p where p.id=:projeto and p.empresaId=:empresa", Long.class)
            .setParameter("projeto", projetoId).setParameter("empresa", empresaId).setMaxResults(1).getResultList().isEmpty();
        if (!owns) return List.of();
        return entityManager.createQuery("select c from ContratoServicoEntity c where c.empresaId=:empresa and c.projetoObraId=:projeto order by c.dataInicio desc,c.id desc",
                ContratoServicoEntity.class).setParameter("empresa", empresaId).setParameter("projeto", projetoId).setMaxResults(1000).getResultList()
            .stream().map(ContratoServicoJpaAdapter::toResumo).toList();
    }

    @Override @Transactional
    public ContratoServicoResumo cadastrar(long empresaId, NovoContratoServico dados) {
        boolean projectOwned = !entityManager.createQuery("select p.id from ProjetoObraEntity p where p.id=:id and p.empresaId=:empresa", Long.class)
            .setParameter("id", dados.projetoObraId()).setParameter("empresa", empresaId).setMaxResults(1).getResultList().isEmpty();
        boolean supplierOwned = !entityManager.createQuery("select f.id from FornecedorB2BEntity f where f.id=:id and f.empresaId=:empresa and f.arquivado=false", Long.class)
            .setParameter("id", dados.fornecedorB2bId()).setParameter("empresa", empresaId).setMaxResults(1).getResultList().isEmpty();
        if (!projectOwned || !supplierOwned)
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Projeto ou fornecedor não encontrado nesta empresa.");
        var entity = ContratoServicoEntity.builder().empresaId(empresaId).projetoObraId(dados.projetoObraId())
            .fornecedorB2bId(dados.fornecedorB2bId()).numeroContrato(dados.numeroContrato().trim())
            .valorTotal(dados.valorTotal()).retencaoTecnicaPct(dados.retencaoTecnicaPct())
            .tempoLimiteSlaHoras(dados.tempoLimiteSlaHoras()).ativo(dados.ativo() == null || dados.ativo())
            .dataInicio(dados.dataInicio()).dataTermino(dados.dataTermino()).build();
        entityManager.persist(entity); entityManager.flush();
        return toResumo(entity);
    }

    private static ContratoServicoResumo toResumo(ContratoServicoEntity c) {
        return new ContratoServicoResumo(c.getId(), c.getEmpresaId(), c.getProjetoObraId(), c.getFornecedorB2bId(),
            c.getNumeroContrato(), c.getValorTotal(), c.getRetencaoTecnicaPct(), c.getTempoLimiteSlaHoras(), c.isAtivo(),
            c.getDataInicio(), c.getDataTermino(), c.getDataCriacao());
    }
}
