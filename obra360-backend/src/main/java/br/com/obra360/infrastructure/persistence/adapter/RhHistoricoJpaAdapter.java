package br.com.obra360.infrastructure.persistence.adapter;

import br.com.obra360.application.port.out.RhHistoricoPort;
import br.com.obra360.domain.entity.EquipeTrabalhoEntity;
import br.com.obra360.domain.entity.ProjetoObraEntity;
import br.com.obra360.domain.entity.RhEstruturaEntity;
import br.com.obra360.domain.entity.RhHistoricoEntity;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.persistence.EntityManager;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Repository
@RequiredArgsConstructor
public class RhHistoricoJpaAdapter implements RhHistoricoPort {
    private final EntityManager em;
    private final ObjectMapper mapper;

    @Override
    public String estrutura(Long id) {
        var row = id == null ? null : em.find(RhEstruturaEntity.class, id);
        return row == null ? null : row.getNome();
    }

    @Override
    public String projeto(Long id) {
        var row = id == null ? null : em.find(ProjetoObraEntity.class, id);
        return row == null ? null : row.getNome();
    }

    @Override
    public String equipe(Long id) {
        var row = id == null ? null : em.find(EquipeTrabalhoEntity.class, id);
        return row == null ? null : row.getNomeEquipe();
    }

    @Override
    public boolean temHistorico(Long empresaId, Long funcionarioId) {
        return em.createQuery("select count(e) from RhHistoricoEntity e where e.empresaId=:empresa and e.funcionarioId=:funcionario", Long.class)
            .setParameter("empresa", empresaId).setParameter("funcionario", funcionarioId).getSingleResult() > 0;
    }

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public void registrar(Evento evento) {
        var row = new RhHistoricoEntity();
        row.setEmpresaId(evento.empresaId());
        row.setFuncionarioId(evento.funcionarioId());
        row.setUsuarioId(evento.autorId());
        row.setTipo(evento.tipo());
        row.setMotivo(evento.motivo());
        row.setDataReferencia(evento.data());
        row.setCamposAlterados(String.join(",", evento.campos()));
        row.setEstadoAnterior(evento.anterior() == null ? null : json(evento.anterior()));
        row.setEstadoAtual(json(evento.atual()));
        em.persist(row);
    }

    private String json(Map<String, Object> value) {
        try {
            return mapper.writeValueAsString(value);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException(e);
        }
    }
}
