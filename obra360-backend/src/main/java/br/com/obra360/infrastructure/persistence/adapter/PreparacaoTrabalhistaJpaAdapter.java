package br.com.obra360.infrastructure.persistence.adapter;

import br.com.obra360.application.model.LancamentoExportacaoFolha;
import br.com.obra360.application.model.ResultadoExportacaoFolha;
import br.com.obra360.application.port.out.PreparacaoTrabalhistaPort;
import br.com.obra360.domain.entity.LogAuditoriaEntity;
import br.com.obra360.domain.entity.RhFolhaEntity;
import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;

@Repository
public class PreparacaoTrabalhistaJpaAdapter implements PreparacaoTrabalhistaPort {
    private final EntityManager entityManager;
    public PreparacaoTrabalhistaJpaAdapter(EntityManager entityManager) { this.entityManager = entityManager; }

    @Override @Transactional(readOnly = true)
    public long contarFuncionariosAtivos(Long empresaId) {
        return entityManager.createQuery("select count(f) from RhFuncionarioEntity f where f.empresaId=:tenant and f.situacao<>'DESLIGADO'", Long.class)
            .setParameter("tenant", empresaId).getSingleResult();
    }

    @Override @Transactional
    public ResultadoExportacaoFolha carregarExportacao(Long empresaId, long folhaId, long actorId) {
        RhFolhaEntity folha = entityManager.find(RhFolhaEntity.class, folhaId);
        if (folha == null || empresaId == null || !empresaId.equals(folha.getEmpresaId()))
            return new ResultadoExportacaoFolha.FolhaNaoEncontrada();
        if (!List.of("FECHADA", "PAGA").contains(folha.getSituacao()))
            return new ResultadoExportacaoFolha.FolhaNaoFechada();

        List<LancamentoExportacaoFolha> rows = entityManager.createQuery(
                "select f.matricula,f.nome,h.competencia,e.codigo,e.descricao,e.natureza,e.valor " +
                "from RhLancamentoEntity e join RhFuncionarioEntity f on f.id=e.funcionarioId and f.empresaId=e.empresaId " +
                "join RhFolhaEntity h on h.id=e.folhaId and h.empresaId=e.empresaId " +
                "where e.empresaId=:tenant and h.id=:id order by f.matricula,e.id", Object[].class)
            .setParameter("tenant", empresaId).setParameter("id", folha.getId()).setMaxResults(10001)
            .getResultList().stream().map(this::toLancamento).toList();
        if (rows.size() > 10000) return new ResultadoExportacaoFolha.LimiteExcedido();

        entityManager.persist(LogAuditoriaEntity.builder().empresaId(empresaId).usuarioId(actorId)
            .acao("RH_EXPORTAR_CONTABILIDADE").entidadeAfetada("rh_folha").entidadeId(folha.getId()).build());
        return new ResultadoExportacaoFolha.Valida(folha.getId(), rows);
    }

    private LancamentoExportacaoFolha toLancamento(Object[] row) {
        return new LancamentoExportacaoFolha((String) row[0], (String) row[1], String.valueOf(row[2]),
            (String) row[3], (String) row[4], (String) row[5], (java.math.BigDecimal) row[6]);
    }
}
