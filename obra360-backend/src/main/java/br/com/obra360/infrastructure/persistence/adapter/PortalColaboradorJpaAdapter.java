package br.com.obra360.infrastructure.persistence.adapter;

import br.com.obra360.application.port.out.PortalColaboradorPort;
import br.com.obra360.domain.entity.*;
import br.com.obra360.domain.exception.RecursoNaoEncontradoException;
import jakarta.persistence.EntityManager;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
@RequiredArgsConstructor
public class PortalColaboradorJpaAdapter implements PortalColaboradorPort {
    private final EntityManager em;

    @Override
    @Transactional(readOnly = true)
    public Optional<Perfil> consultarPerfil(Long empresaId, Long usuarioId) {
        var employees = em.createQuery("select f from RhFuncionarioEntity f where f.empresaId=:empresa and f.usuarioId=:usuario and f.situacao='ATIVO'", RhFuncionarioEntity.class)
                .setParameter("empresa", empresaId).setParameter("usuario", usuarioId).setMaxResults(2).getResultList();
        if (employees.size() != 1) return Optional.empty();
        var employee = employees.get(0);
        var department = em.createQuery("select e from RhEstruturaEntity e where e.id=:id and e.empresaId=:empresa", RhEstruturaEntity.class)
                .setParameter("id", employee.getDepartamentoId()).setParameter("empresa", empresaId).getResultStream().findFirst();
        var job = em.createQuery("select e from RhEstruturaEntity e where e.id=:id and e.empresaId=:empresa", RhEstruturaEntity.class)
                .setParameter("id", employee.getCargoId()).setParameter("empresa", empresaId).getResultStream().findFirst();
        if (department.isEmpty() || job.isEmpty()) return Optional.empty();
        return Optional.of(new Perfil(employee.getNome(), employee.getMatricula(), employee.getSituacao(),
                employee.getAdmissao(), department.get().getNome(), job.get().getNome(), employee.getJornadaSemanalMinutos()));
    }

    @Override
    @Transactional(readOnly = true)
    public PaginaPontos listarPontos(Long empresaId, Long usuarioId, int page, int size) {
        Long employeeId = funcionarioId(empresaId, usuarioId);
        String where = " from RhPontoEntity p where p.empresaId=:empresa and p.funcionarioId=:funcionario";
        var items = em.createQuery("select p" + where + " order by p.data desc,p.id desc", RhPontoEntity.class)
                .setParameter("empresa", empresaId).setParameter("funcionario", employeeId)
                .setFirstResult(page * size).setMaxResults(size).getResultList().stream()
                .map(p -> new Ponto(p.getData(), p.getEntrada(), p.getSaidaIntervalo(), p.getRetornoIntervalo(),
                        p.getSaida(), p.getMinutosTrabalhados(), p.getObservacao(), p.getSituacao())).toList();
        long total = em.createQuery("select count(p)" + where, Long.class)
                .setParameter("empresa", empresaId).setParameter("funcionario", employeeId).getSingleResult();
        return new PaginaPontos(items, total, page, size);
    }

    @Override
    @Transactional(readOnly = true)
    public List<Folha> listarFolhas(Long empresaId, Long usuarioId, int limit) {
        Long employeeId = funcionarioId(empresaId, usuarioId);
        return em.createQuery("select h from RhFolhaEntity h where h.empresaId=:empresa and h.situacao in ('FECHADA','PAGA') and h.id in (select l.folhaId from RhLancamentoEntity l where l.empresaId=:empresa and l.funcionarioId=:funcionario) order by h.competencia desc", RhFolhaEntity.class)
                .setParameter("empresa", empresaId).setParameter("funcionario", employeeId).setMaxResults(limit).getResultList().stream()
                .map(h -> new Folha(h.getId(), h.getCompetencia(), h.getSituacao())).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Demonstrativo> consultarDemonstrativo(Long empresaId, Long usuarioId, Long folhaId) {
        Long employeeId = funcionarioId(empresaId, usuarioId);
        var payrolls = em.createQuery("select h from RhFolhaEntity h where h.id=:folha and h.empresaId=:empresa and h.situacao in ('FECHADA','PAGA')", RhFolhaEntity.class)
                .setParameter("folha", folhaId).setParameter("empresa", empresaId).setMaxResults(1).getResultList();
        if (payrolls.isEmpty()) return Optional.empty();
        var entries = em.createQuery("select l from RhLancamentoEntity l where l.empresaId=:empresa and l.funcionarioId=:funcionario and l.folhaId=:folha order by l.codigo", RhLancamentoEntity.class)
                .setParameter("empresa", empresaId).setParameter("funcionario", employeeId).setParameter("folha", folhaId).getResultList();
        if (entries.isEmpty()) return Optional.empty();
        BigDecimal income = BigDecimal.ZERO, discount = BigDecimal.ZERO;
        for (var entry : entries) {
            if ("PROVENTO".equals(entry.getNatureza())) income = income.add(entry.getValor());
            else discount = discount.add(entry.getValor());
        }
        var payroll = payrolls.get(0);
        var items = entries.stream().map(e -> new Lancamento(e.getCodigo(), e.getDescricao(), e.getNatureza(), e.getValor())).toList();
        return Optional.of(new Demonstrativo(payroll.getCompetencia(), payroll.getSituacao(), income, discount,
                income.subtract(discount), items));
    }

    private Long funcionarioId(Long empresaId, Long usuarioId) {
        var employees = em.createQuery("select f from RhFuncionarioEntity f where f.empresaId=:empresa and f.usuarioId=:usuario and f.situacao='ATIVO'", RhFuncionarioEntity.class)
                .setParameter("empresa", empresaId).setParameter("usuario", usuarioId).setMaxResults(2).getResultList();
        if (employees.size() != 1) throw new RecursoNaoEncontradoException("Cadastro funcional ativo não encontrado para esta conta.");
        return employees.get(0).getId();
    }
}
