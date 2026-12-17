package br.com.obra360.infrastructure.persistence.adapter;

import br.com.obra360.application.model.UnidadeImobiliariaResumo;
import br.com.obra360.application.port.out.UnidadeImobiliariaReadPort;
import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;

@Repository
public class UnidadeImobiliariaJpaReadAdapter implements UnidadeImobiliariaReadPort {
    private final EntityManager entityManager;

    public UnidadeImobiliariaJpaReadAdapter(EntityManager entityManager) {
        this.entityManager = entityManager;
    }

    @Override
    @Transactional(readOnly = true)
    public List<UnidadeImobiliariaResumo> listarPorProjeto(long empresaId, long projetoId) {
        boolean projetoDaEmpresa = !entityManager.createQuery(
                "select p.id from ProjetoObraEntity p where p.id=:projeto and p.empresaId=:empresa", Long.class)
            .setParameter("projeto", projetoId).setParameter("empresa", empresaId).setMaxResults(1).getResultList().isEmpty();
        if (!projetoDaEmpresa) return List.of();

        return entityManager.createQuery("select new br.com.obra360.application.model.UnidadeImobiliariaResumo(" +
                "u.id,u.projetoObraId,u.reservaUsuarioId,u.codigoUnidade,u.areaPrivativaM2,u.valorTabela," +
                "u.statusVenda,u.sistemaAmortizacao,u.indiceCorrecao,u.dataCriacao) " +
                "from UnidadeImobiliariaEntity u where u.projetoObraId=:projeto order by u.codigoUnidade,u.id",
                UnidadeImobiliariaResumo.class)
            .setParameter("projeto", projetoId).setMaxResults(1000).getResultList();
    }
}
