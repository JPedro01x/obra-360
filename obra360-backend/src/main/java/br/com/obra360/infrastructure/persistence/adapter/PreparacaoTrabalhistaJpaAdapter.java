package br.com.obra360.infrastructure.persistence.adapter;

import br.com.obra360.application.port.out.PreparacaoTrabalhistaPort;
import br.com.obra360.application.service.OperacaoService;
import br.com.obra360.domain.entity.RhFolhaEntity;
import jakarta.persistence.EntityManager;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
@RequiredArgsConstructor
public class PreparacaoTrabalhistaJpaAdapter implements PreparacaoTrabalhistaPort {
    private final EntityManager em;
    private final OperacaoService operations;

    @Override
    @Transactional(readOnly = true)
    public long contarFuncionariosAtivos(Long empresaId) {
        return em.createQuery("select count(f) from RhFuncionarioEntity f where f.empresaId=:empresa and f.situacao<>'DESLIGADO'", Long.class)
                .setParameter("empresa", empresaId).getSingleResult();
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<String> situacaoFolha(Long empresaId, Long folhaId) {
        return em.createQuery("select f.situacao from RhFolhaEntity f where f.id=:folha and f.empresaId=:empresa", String.class)
                .setParameter("folha", folhaId).setParameter("empresa", empresaId).setMaxResults(1).getResultStream().findFirst();
    }

    @Override
    @Transactional(readOnly = true)
    public java.util.List<Lancamento> listarLancamentos(Long empresaId, Long folhaId, int limite) {
        return em.createQuery("select f.matricula,f.nome,h.competencia,e.codigo,e.descricao,e.natureza,e.valor from RhLancamentoEntity e join RhFuncionarioEntity f on f.id=e.funcionarioId and f.empresaId=e.empresaId join RhFolhaEntity h on h.id=e.folhaId and h.empresaId=e.empresaId where e.empresaId=:empresa and h.id=:folha order by f.matricula,e.id", Object[].class)
                .setParameter("empresa", empresaId).setParameter("folha", folhaId).setMaxResults(limite).getResultList().stream()
                .map(row -> new Lancamento((String) row[0], (String) row[1], (String) row[2], (String) row[3],
                        (String) row[4], (String) row[5], (java.math.BigDecimal) row[6])).toList();
    }

    @Override
    @Transactional
    public void registrarExportacao(Long folhaId, Long usuarioId) {
        operations.audit("RH_EXPORTAR_CONTABILIDADE", "rh_folha", folhaId, usuarioId);
    }
}
