package br.com.obra360.infrastructure.persistence.adapter;

import br.com.obra360.application.exception.RecursosHumanosConsultaException;
import br.com.obra360.application.port.out.RecursosHumanosConsultaPort;
import br.com.obra360.domain.entity.*;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.persistence.EntityManager;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDate;
import java.util.*;

@Repository
@RequiredArgsConstructor
public class RecursosHumanosConsultaJpaAdapter implements RecursosHumanosConsultaPort {
    private static final Map<String, Class<? extends RhBase>> TYPES = Map.of(
            "estrutura", RhEstruturaEntity.class, "funcionarios", RhFuncionarioEntity.class, "ponto", RhPontoEntity.class,
            "afastamentos", RhAfastamentoEntity.class, "beneficios", RhBeneficioEntity.class, "folhas", RhFolhaEntity.class,
            "lancamentos", RhLancamentoEntity.class, "treinamentos", RhTreinamentoEntity.class, "vagas", RhVagaEntity.class,
            "candidatos", RhCandidatoEntity.class);
    private final EntityManager em;
    private final ObjectMapper mapper;

    @Override @Transactional(readOnly = true)
    public Page listar(long empresaId, String recurso, int pagina, int tamanho, Long funcionarioId, Long folhaId, String busca) {
        var type = TYPES.get(recurso);
        String where = " from " + type.getSimpleName() + " e where e.empresaId=:t";
        if (type == RhCandidatoEntity.class || type == RhLancamentoEntity.class) where += " and e.arquivado=false";
        Map<String, Object> params = new HashMap<>(); params.put("t", empresaId);
        if (funcionarioId != null && Set.of("ponto", "afastamentos", "beneficios", "treinamentos", "lancamentos").contains(recurso)) { where += " and e.funcionarioId=:f"; params.put("f", funcionarioId); }
        if (folhaId != null && recurso.equals("lancamentos")) { where += " and e.folhaId=:h"; params.put("h", folhaId); }
        if (!busca.isBlank() && Set.of("funcionarios", "estrutura", "vagas", "candidatos").contains(recurso)) {
            String field = recurso.equals("vagas") ? "titulo" : "nome"; where += " and lower(e." + field + ") like :q"; params.put("q", "%" + busca.trim().toLowerCase(Locale.ROOT) + "%");
        }
        var count = em.createQuery("select count(e)" + where, Long.class); var rows = em.createQuery("select e" + where + " order by e.id desc", type);
        params.forEach((key, value) -> { count.setParameter(key, value); rows.setParameter(key, value); });
        var items = rows.setFirstResult(pagina * tamanho).setMaxResults(tamanho).getResultList().stream().map(this::safe).toList();
        return new Page(items, count.getSingleResult(), pagina, tamanho);
    }

    @Override @Transactional(readOnly = true)
    public Map<String, Object> detalhes(long empresaId, String recurso, long id) {
        var type = TYPES.get(recurso); var entity = em.find(type, id);
        if (entity == null || !Long.valueOf(empresaId).equals(entity.getEmpresaId())) throw missing("Registro não encontrado nesta empresa.");
        return toMap(entity);
    }

    @Override @Transactional(readOnly = true)
    public List<Map<String, Object>> opcoes(long empresaId, String recurso, String busca, Long departamentoId, Long projetoObraId) {
        String type, field, extra = "";
        switch (recurso) {
            case "departamentos" -> { type = "RhEstruturaEntity"; field = "nome"; extra = " and e.tipo='DEPARTAMENTO' and e.ativo=true"; }
            case "cargos" -> { type = "RhEstruturaEntity"; field = "nome"; extra = " and e.tipo='CARGO' and e.ativo=true"; }
            case "funcionarios" -> { type = "RhFuncionarioEntity"; field = "nome"; }
            case "folhas" -> { type = "RhFolhaEntity"; field = "competencia"; }
            case "vagas" -> { type = "RhVagaEntity"; field = "titulo"; }
            case "usuarios" -> { type = "UsuarioEntity"; field = "nome"; extra = " and e.ativo=true"; }
            case "projetos" -> { type = "ProjetoObraEntity"; field = "nome"; }
            case "equipes" -> { type = "EquipeTrabalhoEntity"; field = "nomeEquipe"; extra = " and e.projetoObraId in (select p.id from ProjetoObraEntity p where p.empresaId=:t)"; }
            default -> throw missing("Opção RH não encontrada.");
        }
        String scope = recurso.equals("equipes") ? "1=1" : "e.empresaId=:t";
        if (departamentoId != null) {
            var department = em.createQuery("select e from RhEstruturaEntity e where e.id=:id and e.empresaId=:t", RhEstruturaEntity.class)
                    .setParameter("id", departamentoId).setParameter("t", empresaId).setMaxResults(1).getResultList().stream().findFirst().orElse(null);
            if (department == null || !"DEPARTAMENTO".equals(department.getTipo()) || !Boolean.TRUE.equals(department.getAtivo()))
                throw invalid("O departamento selecionado não está ativo nesta empresa. Atualize a seleção antes de escolher a função.");
            extra += " and e.departamentoId=:department";
        }
        if (projetoObraId != null) {
            var project = em.find(ProjetoObraEntity.class, projetoObraId);
            if (project == null || !Long.valueOf(empresaId).equals(project.getEmpresaId())) throw missing("Obra não encontrada nesta empresa.");
            extra += " and e.projetoObraId=:project";
        }
        var query = em.createQuery("select e.id,e." + field + " from " + type + " e where " + scope + extra + " and lower(e." + field + ") like :q order by e." + field, Object[].class)
                .setParameter("t", empresaId).setParameter("q", "%" + busca.trim().toLowerCase(Locale.ROOT) + "%").setMaxResults(200);
        if (departamentoId != null) query.setParameter("department", departamentoId);
        if (projetoObraId != null) query.setParameter("project", projetoObraId);
        return query.getResultList().stream().map(row -> Map.<String, Object>of("id", row[0], "nome", row[1])).toList();
    }

    @Override @Transactional(readOnly = true)
    public Map<String, Object> resumo(long empresaId) {
        long staff = em.createQuery("select count(e) from RhFuncionarioEntity e where e.empresaId=:t and e.situacao='ATIVO'", Long.class).setParameter("t", empresaId).getSingleResult();
        long pending = em.createQuery("select count(e) from RhAfastamentoEntity e where e.empresaId=:t and e.situacao='SOLICITADO'", Long.class).setParameter("t", empresaId).getSingleResult();
        long expiring = em.createQuery("select count(e) from RhTreinamentoEntity e where e.empresaId=:t and e.validade<=:d", Long.class).setParameter("t", empresaId).setParameter("d", LocalDate.now().plusDays(30)).getSingleResult();
        long vacancies = em.createQuery("select count(e) from RhVagaEntity e where e.empresaId=:t and e.situacao='ABERTA'", Long.class).setParameter("t", empresaId).getSingleResult();
        return Map.of("funcionariosAtivos", staff, "solicitacoesPendentes", pending, "validadesAte30Dias", expiring, "vagasAbertas", vacancies);
    }

    private Map<String, Object> safe(RhBase entity) {
        if (entity instanceof RhFuncionarioEntity employee) {
            Map<String, Object> value = toMap(employee); String cpf = employee.getCpf(); value.put("cpf", "***.***." + cpf.substring(6, 9) + "-**");
            var department = em.find(RhEstruturaEntity.class, employee.getDepartamentoId()); var job = em.find(RhEstruturaEntity.class, employee.getCargoId());
            value.put("departamentoNome", department != null && employee.getEmpresaId().equals(department.getEmpresaId()) ? department.getNome() : null);
            value.put("cargoNome", job != null && employee.getEmpresaId().equals(job.getEmpresaId()) ? job.getNome() : null); return value;
        }
        return toMap(entity);
    }
    private Map<String, Object> toMap(Object entity) { return mapper.convertValue(entity, new TypeReference<>() { }); }
    private RecursosHumanosConsultaException missing(String message) { return new RecursosHumanosConsultaException(RecursosHumanosConsultaException.Codigo.NAO_ENCONTRADO, message); }
    private RecursosHumanosConsultaException invalid(String message) { return new RecursosHumanosConsultaException(RecursosHumanosConsultaException.Codigo.INVALIDO, message); }
}
