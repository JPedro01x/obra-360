package br.com.obra360.infrastructure.persistence.adapter;

import br.com.obra360.application.model.PaginaHistoricoRh;
import br.com.obra360.application.model.RegistroHistoricoRh;
import br.com.obra360.application.port.out.ConsultarHistoricoRhPort;
import br.com.obra360.domain.entity.LogAuditoriaEntity;
import br.com.obra360.domain.entity.RhFuncionarioEntity;
import br.com.obra360.domain.entity.RhHistoricoEntity;
import br.com.obra360.domain.entity.UsuarioEntity;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.persistence.EntityManager;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Repository
public class ConsultarHistoricoRhJpaAdapter implements ConsultarHistoricoRhPort {
    private final EntityManager entityManager;
    private final ObjectMapper mapper;

    public ConsultarHistoricoRhJpaAdapter(EntityManager entityManager, ObjectMapper mapper) {
        this.entityManager = entityManager;
        this.mapper = mapper;
    }

    @Override
    @Transactional
    public PaginaHistoricoRh consultar(long empresaId, long usuarioAutorId, Long funcionarioId, int page, int size) {
        if (funcionarioId != null) {
            var employee = entityManager.find(RhFuncionarioEntity.class, funcionarioId);
            if (employee == null || !Long.valueOf(empresaId).equals(employee.getEmpresaId())) {
                throw new ResponseStatusException(HttpStatus.NOT_FOUND);
            }
        }
        String where = " from RhHistoricoEntity e where e.empresaId=:tenant"
                + (funcionarioId == null ? "" : " and e.funcionarioId=:employee");
        var rows = entityManager.createQuery("select e" + where + " order by e.id desc", RhHistoricoEntity.class);
        var count = entityManager.createQuery("select count(e)" + where, Long.class);
        rows.setParameter("tenant", empresaId);
        count.setParameter("tenant", empresaId);
        if (funcionarioId != null) {
            rows.setParameter("employee", funcionarioId);
            count.setParameter("employee", funcionarioId);
        }
        List<RegistroHistoricoRh> items = rows.setFirstResult(page * size).setMaxResults(size).getResultList()
                .stream().map(this::toModel).toList();
        long total = count.getSingleResult();
        entityManager.persist(LogAuditoriaEntity.builder().empresaId(empresaId).usuarioId(usuarioAutorId)
                .acao("RH_CONSULTAR_HISTORICO").entidadeAfetada("rh_funcionario").entidadeId(funcionarioId).build());
        return new PaginaHistoricoRh(items, total, page, size);
    }

    private RegistroHistoricoRh toModel(RhHistoricoEntity entity) {
        var actor = entityManager.find(UsuarioEntity.class, entity.getUsuarioId());
        try {
            Object before = entity.getEstadoAnterior() == null ? null : mapper.readValue(entity.getEstadoAnterior(), Object.class);
            Object after = mapper.readValue(entity.getEstadoAtual(), Object.class);
            List<String> changed = entity.getCamposAlterados().isEmpty() ? List.of()
                    : List.of(entity.getCamposAlterados().split(","));
            return new RegistroHistoricoRh(entity.getId(), entity.getFuncionarioId(), entity.getUsuarioId(),
                    actor == null ? "Usuário #" + entity.getUsuarioId() : actor.getNome(), entity.getTipo(),
                    entity.getMotivo(), entity.getDataReferencia(), entity.getCriadoEm(), changed, before, after);
        } catch (Exception exception) {
            throw new IllegalStateException("Histórico de RH contém estado JSON inválido.", exception);
        }
    }
}
