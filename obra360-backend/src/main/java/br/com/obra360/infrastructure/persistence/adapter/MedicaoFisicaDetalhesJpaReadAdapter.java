package br.com.obra360.infrastructure.persistence.adapter;

import br.com.obra360.application.model.MedicaoFisicaAnexoResumo;
import br.com.obra360.application.model.MedicaoFisicaHistoricoEvento;
import br.com.obra360.application.port.out.MedicaoFisicaDetalhesReadPort;
import br.com.obra360.domain.entity.MedicaoFisicaAnexoEntity;
import br.com.obra360.domain.entity.MedicaoFisicaEntity;
import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Repository
@Transactional(readOnly = true)
public class MedicaoFisicaDetalhesJpaReadAdapter implements MedicaoFisicaDetalhesReadPort {
    private final EntityManager entityManager;

    public MedicaoFisicaDetalhesJpaReadAdapter(EntityManager entityManager) {
        this.entityManager = entityManager;
    }

    @Override
    @SuppressWarnings("unchecked")
    public Optional<List<MedicaoFisicaHistoricoEvento>> historico(long empresaId, long medicaoId) {
        if (!exists(empresaId, medicaoId)) return Optional.empty();
        List<Object[]> rows = entityManager.createNativeQuery("select e.id,e.usuario_id,u.nome,e.acao,e.status_anterior,e.status_novo,e.criado_em from medicao_fisica_evento e join usuario u on u.id=e.usuario_id and u.empresa_id=e.empresa_id where e.empresa_id=:t and e.medicao_id=:m order by e.criado_em,e.id")
            .setParameter("t", empresaId).setParameter("m", medicaoId).getResultList();
        return Optional.of(rows.stream().map(row -> new MedicaoFisicaHistoricoEvento(((Number) row[0]).longValue(),
            ((Number) row[1]).longValue(), String.valueOf(row[2]), String.valueOf(row[3]),
            row[4] == null ? null : String.valueOf(row[4]), String.valueOf(row[5]), String.valueOf(row[6]))).toList());
    }

    @Override
    public Optional<List<MedicaoFisicaAnexoResumo>> anexos(long empresaId, long medicaoId) {
        if (!exists(empresaId, medicaoId)) return Optional.empty();
        var rows = entityManager.createQuery("select a from MedicaoFisicaAnexoEntity a where a.empresaId=:t and a.medicaoId=:m order by a.criadoEm,a.id", MedicaoFisicaAnexoEntity.class)
            .setParameter("t", empresaId).setParameter("m", medicaoId).getResultList();
        return Optional.of(rows.stream().map(a -> new MedicaoFisicaAnexoResumo(a.getId(), a.getNomeArquivo(), a.getMime(),
            a.getTamanho(), a.getSha256(), a.getUsuarioId(), String.valueOf(a.getCriadoEm()))).toList());
    }

    private boolean exists(long empresaId, long medicaoId) {
        return !entityManager.createQuery("select m.id from MedicaoFisicaEntity m where m.id=:id and m.empresaId=:empresa", Long.class)
            .setParameter("id", medicaoId).setParameter("empresa", empresaId).setMaxResults(1).getResultList().isEmpty();
    }
}
