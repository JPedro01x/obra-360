package br.com.obra360.infrastructure.persistence.adapter;

import br.com.obra360.application.model.PortalColaborador;
import br.com.obra360.application.port.out.PortalColaboradorReadPort;
import br.com.obra360.domain.entity.*;
import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

@Repository
@Transactional(readOnly = true)
public class PortalColaboradorJpaReadAdapter implements PortalColaboradorReadPort {
    private final EntityManager entityManager;

    public PortalColaboradorJpaReadAdapter(EntityManager entityManager) {
        this.entityManager = entityManager;
    }

    @Override
    public Optional<PortalColaborador.Perfil> perfil(long empresaId, long usuarioId) {
        var employees = entityManager.createQuery("select f from RhFuncionarioEntity f where f.empresaId=:empresa and f.usuarioId=:usuario and f.situacao='ATIVO'", RhFuncionarioEntity.class)
            .setParameter("empresa", empresaId).setParameter("usuario", usuarioId).setMaxResults(2).getResultList();
        if (employees.size() != 1) return Optional.empty();
        var employee = employees.get(0);
        var department = entityManager.createQuery("select e from RhEstruturaEntity e where e.id=:id and e.empresaId=:empresa", RhEstruturaEntity.class)
            .setParameter("id", employee.getDepartamentoId()).setParameter("empresa", empresaId).getResultList().stream().findFirst();
        var role = entityManager.createQuery("select e from RhEstruturaEntity e where e.id=:id and e.empresaId=:empresa", RhEstruturaEntity.class)
            .setParameter("id", employee.getCargoId()).setParameter("empresa", empresaId).getResultList().stream().findFirst();
        if (department.isEmpty() || role.isEmpty()) return Optional.empty();
        return Optional.of(new PortalColaborador.Perfil(employee.getNome(), employee.getMatricula(), employee.getSituacao(),
            employee.getAdmissao(), department.get().getNome(), role.get().getNome(), employee.getJornadaSemanalMinutos()));
    }

    @Override
    public Optional<PortalColaborador.PaginaPonto> ponto(long empresaId, long usuarioId, int page) {
        var employee = employee(empresaId, usuarioId);
        if (employee.isEmpty()) return Optional.empty();
        long funcionarioId = employee.get().getId();
        String where = " from RhPontoEntity p where p.empresaId=:empresa and p.funcionarioId=:funcionario";
        var rows = entityManager.createQuery("select p" + where + " order by p.data desc,p.id desc", RhPontoEntity.class)
            .setParameter("empresa", empresaId).setParameter("funcionario", funcionarioId)
            .setFirstResult(page * 25).setMaxResults(25).getResultList();
        long count = entityManager.createQuery("select count(p)" + where, Long.class)
            .setParameter("empresa", empresaId).setParameter("funcionario", funcionarioId).getSingleResult();
        var items = rows.stream().map(p -> new PortalColaborador.MarcacaoPonto(p.getId(), p.getEmpresaId(), p.getCriadoEm(),
            p.getVersao(), p.getFuncionarioId(), p.getData(), p.getEntrada(), p.getSaidaIntervalo(), p.getRetornoIntervalo(),
            p.getSaida(), p.getMinutosTrabalhados(), p.getObservacao(), p.getSituacao())).toList();
        return Optional.of(new PortalColaborador.PaginaPonto(items, count, page, 25));
    }

    @Override
    public Optional<List<PortalColaborador.FolhaResumo>> folhas(long empresaId, long usuarioId) {
        var employee = employee(empresaId, usuarioId);
        if (employee.isEmpty()) return Optional.empty();
        var rows = entityManager.createQuery("select h from RhFolhaEntity h where h.empresaId=:empresa and h.situacao in ('FECHADA','PAGA') and h.id in (select l.folhaId from RhLancamentoEntity l where l.empresaId=:empresa and l.funcionarioId=:funcionario) order by h.competencia desc", RhFolhaEntity.class)
            .setParameter("empresa", empresaId).setParameter("funcionario", employee.get().getId()).setMaxResults(120).getResultList();
        return Optional.of(rows.stream().map(h -> new PortalColaborador.FolhaResumo(h.getId(), h.getCompetencia(), h.getSituacao())).toList());
    }

    @Override
    public Optional<PortalColaborador.Demonstrativo> demonstrativo(long empresaId, long usuarioId, long folhaId) {
        var employee = employee(empresaId, usuarioId);
        if (employee.isEmpty()) return Optional.empty();
        var sheets = entityManager.createQuery("select h from RhFolhaEntity h where h.id=:id and h.empresaId=:empresa and h.situacao in ('FECHADA','PAGA') and h.id in (select l.folhaId from RhLancamentoEntity l where l.empresaId=:empresa and l.funcionarioId=:funcionario)", RhFolhaEntity.class)
            .setParameter("id", folhaId).setParameter("empresa", empresaId).setParameter("funcionario", employee.get().getId()).setMaxResults(1).getResultList();
        if (sheets.isEmpty()) return Optional.empty();
        var entries = entityManager.createQuery("select l from RhLancamentoEntity l where l.empresaId=:empresa and l.funcionarioId=:funcionario and l.folhaId=:folha order by l.codigo", RhLancamentoEntity.class)
            .setParameter("empresa", empresaId).setParameter("funcionario", employee.get().getId()).setParameter("folha", folhaId).getResultList();
        if (entries.isEmpty()) return Optional.empty();
        BigDecimal income = BigDecimal.ZERO, discount = BigDecimal.ZERO;
        for (var entry : entries) {
            if ("PROVENTO".equals(entry.getNatureza())) income = income.add(entry.getValor());
            else discount = discount.add(entry.getValor());
        }
        var lines = entries.stream().map(l -> new PortalColaborador.Lancamento(l.getCodigo(), l.getDescricao(), l.getNatureza(), l.getValor())).toList();
        var sheet = sheets.get(0);
        return Optional.of(new PortalColaborador.Demonstrativo(sheet.getCompetencia(), sheet.getSituacao(), income,
            discount, income.subtract(discount), lines));
    }

    private Optional<RhFuncionarioEntity> employee(long empresaId, long usuarioId) {
        var rows = entityManager.createQuery("select f from RhFuncionarioEntity f where f.empresaId=:empresa and f.usuarioId=:usuario and f.situacao='ATIVO'", RhFuncionarioEntity.class)
            .setParameter("empresa", empresaId).setParameter("usuario", usuarioId).setMaxResults(2).getResultList();
        return rows.size() == 1 ? Optional.of(rows.get(0)) : Optional.empty();
    }
}
