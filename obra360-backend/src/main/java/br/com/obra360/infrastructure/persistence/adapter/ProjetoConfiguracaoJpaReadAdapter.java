package br.com.obra360.infrastructure.persistence.adapter;

import br.com.obra360.application.model.EquipeDisponivelProjeto;
import br.com.obra360.application.model.EquipeOpcaoProjeto;
import br.com.obra360.application.model.FuncionarioOpcaoProjeto;
import br.com.obra360.application.model.OpcoesConfiguracaoProjeto;
import br.com.obra360.application.port.out.ProjetoConfiguracaoReadPort;
import br.com.obra360.domain.entity.EquipeTrabalhoEntity;
import br.com.obra360.domain.entity.ProjetoObraEntity;
import br.com.obra360.domain.entity.RhFuncionarioEntity;
import jakarta.persistence.EntityManager;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Repository
public class ProjetoConfiguracaoJpaReadAdapter implements ProjetoConfiguracaoReadPort {
    private final EntityManager entityManager;

    public ProjetoConfiguracaoJpaReadAdapter(EntityManager entityManager) {
        this.entityManager = entityManager;
    }

    @Override
    @Transactional(readOnly = true)
    public List<EquipeDisponivelProjeto> listarEquipesDisponiveis(long empresaId, long projetoId) {
        requireProject(empresaId, projetoId);
        return entityManager.createQuery("select e.id,e.nomeEquipe,p.nome from EquipeTrabalhoEntity e " +
                        "join ProjetoObraEntity p on p.id=e.projetoObraId where p.empresaId=:tenant " +
                        "and p.id<>:project and p.arquivado=false and e.arquivado=false order by e.nomeEquipe,e.id", Object[].class)
            .setParameter("tenant", empresaId).setParameter("project", projetoId).setMaxResults(200)
            .getResultList().stream().map(row -> new EquipeDisponivelProjeto((Long) row[0], (String) row[1], (String) row[2])).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public OpcoesConfiguracaoProjeto listarOpcoes(long empresaId, long projetoId) {
        requireProject(empresaId, projetoId);
        var employees = entityManager.createQuery("select f.id,f.nome,f.projetoObraId,f.equipeId from RhFuncionarioEntity f " +
                        "where f.empresaId=:tenant and f.situacao='ATIVO' and (f.projetoObraId is null or f.projetoObraId=:project) " +
                        "order by f.nome", Object[].class)
            .setParameter("tenant", empresaId).setParameter("project", projetoId).setMaxResults(500).getResultList();
        var teams = entityManager.createQuery("select e.id,e.nomeEquipe from EquipeTrabalhoEntity e " +
                        "where e.projetoObraId=:project and e.arquivado=false order by e.nomeEquipe", Object[].class)
            .setParameter("project", projetoId).getResultList();
        return new OpcoesConfiguracaoProjeto(
            employees.stream().map(row -> new FuncionarioOpcaoProjeto((Long) row[0], (String) row[1],
                Long.valueOf(projetoId).equals(row[2]), row[3] == null ? 0L : (Long) row[3])).toList(),
            teams.stream().map(row -> new EquipeOpcaoProjeto((Long) row[0], (String) row[1])).toList());
    }

    private void requireProject(long empresaId, long projetoId) {
        boolean exists = !entityManager.createQuery("select p.id from ProjetoObraEntity p where p.id=:id and p.empresaId=:tenant", Long.class)
            .setParameter("id", projetoId).setParameter("tenant", empresaId).setMaxResults(1).getResultList().isEmpty();
        if (!exists) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Obra não encontrada nesta empresa.");
    }
}
