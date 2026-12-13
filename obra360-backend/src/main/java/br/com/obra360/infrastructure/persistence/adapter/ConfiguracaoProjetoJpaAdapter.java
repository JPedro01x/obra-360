package br.com.obra360.infrastructure.persistence.adapter;

import static br.com.obra360.infrastructure.persistence.adapter.FuncionarioHistoricoMapper.dadosHistorico;

import br.com.obra360.application.exception.ConfiguracaoProjetoException;
import br.com.obra360.application.port.out.ConfiguracaoProjetoPort;
import br.com.obra360.application.service.LojaMaterialService;
import br.com.obra360.application.service.NotificacaoService;
import br.com.obra360.application.service.OperacaoService;
import br.com.obra360.application.service.RhHistoricoService;
import br.com.obra360.domain.entity.*;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import java.util.*;

@Repository
@RequiredArgsConstructor
public class ConfiguracaoProjetoJpaAdapter implements ConfiguracaoProjetoPort {
    private final EntityManager em;
    private final RhHistoricoService rhHistory;
    private final ObjectMapper mapper;
    private final OperacaoService operations;
    private final LojaMaterialService stores;
    private final NotificacaoService notifications;

    @Override @Transactional(readOnly = true)
    public Map<String, Object> resumo(long empresaId, long projetoId, boolean incluirModelos, boolean incluirClientes) {
        var project = project(empresaId, projetoId);
        long staff = count("select count(f) from RhFuncionarioEntity f where f.empresaId=:tenant and f.projetoObraId=:project and f.situacao='ATIVO'", empresaId, projetoId);
        long engineer = em.createQuery("select count(u) from UsuarioEntity u where u.id=:id and u.empresaId=:tenant and u.ativo=true", Long.class)
                .setParameter("id", project.getEngenheiroResponsavelId()).setParameter("tenant", empresaId).getSingleResult();
        long engineerLinked = em.createQuery("select count(f) from RhFuncionarioEntity f where f.empresaId=:tenant and f.projetoObraId=:project and f.usuarioId=:engineerId and f.situacao='ATIVO'", Long.class)
                .setParameter("tenant", empresaId).setParameter("project", projetoId).setParameter("engineerId", project.getEngenheiroResponsavelId()).getSingleResult();
        if (engineer > 0 && engineerLinked == 0) staff++;
        long teams = count("select count(e) from EquipeTrabalhoEntity e where e.projetoObraId=:project and e.arquivado=false", empresaId, projetoId);
        var planned = em.createQuery("from MaterialPlanejadoObraEntity e where e.projetoObraId=:project order by e.id", MaterialPlanejadoObraEntity.class).setParameter("project", projetoId).getResultList();
        long stages = count("select count(e) from EtapaCronogramaEntity e where e.projetoObraId=:project", empresaId, projetoId);
        var models = em.createQuery("select e.documento from ModeloObraEntity e where e.empresaId=:tenant and e.projetoObraId=:project and e.arquivado=false", String.class)
                .setParameter("tenant", empresaId).setParameter("project", projetoId).getResultList();
        long drawings = models.stream().filter(this::hasDrawing).count();
        long clients = count("select count(a) from AcessoExternoEntity a where a.empresaId=:tenant and a.projetoObraId=:project and a.perfil='CLIENTE' and a.unidadeImobiliariaId in (select u.id from UnidadeImobiliariaEntity u where u.projetoObraId=:project)", empresaId, projetoId);
        var exemptions = em.createQuery("select e from ProjetoConfiguracaoEtapaEntity e where e.empresaId=:tenant and e.projetoObraId=:project", ProjetoConfiguracaoEtapaEntity.class)
                .setParameter("tenant", empresaId).setParameter("project", projetoId).getResultList();
        Map<String, ProjetoConfiguracaoEtapaEntity> byStep = new HashMap<>(); exemptions.forEach(e -> byStep.put(e.getEtapa(), e));
        Map<String, Long> quantities = Map.of("responsaveis", staff, "equipe", teams, "materiais", (long)planned.size(), "cronograma", stages, "planta2d", drawings, "cliente", clients);
        List<Map<String, Object>> steps = new ArrayList<>();
        for (String key : List.of("responsaveis", "equipe", "materiais", "cronograma", "planta2d", "cliente")) {
            long quantity = quantities.get(key); var exemption = byStep.get(key); var row = new LinkedHashMap<String, Object>();
            row.put("etapa", key); row.put("status", quantity > 0 ? "CONCLUIDA" : exemption != null ? "NAO_SE_APLICA" : "PENDENTE"); row.put("quantidade", quantity);
            if (exemption != null) row.put("motivoDispensa", exemption.getJustificativa()); steps.add(row);
        }
        var schedule = em.createQuery("from EtapaCronogramaEntity e where e.projetoObraId=:project order by e.ordemExecucao, e.id", EtapaCronogramaEntity.class).setParameter("project", projetoId).setMaxResults(100).getResultList();
        var result = new LinkedHashMap<String, Object>(); result.put("projetoObraId", projetoId); result.put("etapas", steps);
        result.put("inicio", project.getDataInicio()); result.put("entrega", project.getDataPrevisaoFim());
        result.put("cronograma", schedule.stream().map(this::toMap).toList()); result.put("materiais", planned.stream().map(this::toMap).toList());
        result.put("equipes", em.createQuery("from EquipeTrabalhoEntity e where e.projetoObraId=:project and e.arquivado=false order by e.nomeEquipe, e.id", EquipeTrabalhoEntity.class)
                .setParameter("project", projetoId).setMaxResults(100).getResultList().stream().map(this::toMap).toList());
        if (incluirModelos) result.put("modelos", em.createQuery("select new map(e.id as id, e.nome as nome) from ModeloObraEntity e where e.empresaId=:tenant and e.projetoObraId=:project and e.arquivado=false order by e.id", Map.class)
                .setParameter("tenant", empresaId).setParameter("project", projetoId).setMaxResults(100).getResultList());
        if (incluirClientes) result.put("clientes", em.createQuery("select new map(a.id as id, u.nome as nome, unit.codigoUnidade as unidade, unit.id as unidadeId) from AcessoExternoEntity a join UsuarioEntity u on u.id=a.usuarioId and u.empresaId=a.empresaId join UnidadeImobiliariaEntity unit on unit.id=a.unidadeImobiliariaId and unit.projetoObraId=a.projetoObraId where a.empresaId=:tenant and a.projetoObraId=:project and a.perfil='CLIENTE' order by u.nome, a.id", Map.class)
                .setParameter("tenant", empresaId).setParameter("project", projetoId).setMaxResults(100).getResultList());
        return result;
    }

    @Override @Transactional(readOnly = true)
    public List<Map<String, Object>> equipesDisponiveis(long empresaId, long projetoId) {
        project(empresaId, projetoId);
        return em.createQuery("select new map(e.id as id, e.nomeEquipe as nome, p.nome as obra) from EquipeTrabalhoEntity e join ProjetoObraEntity p on p.id=e.projetoObraId where p.empresaId=:tenant and p.id<>:project and p.arquivado=false and e.arquivado=false order by e.nomeEquipe,e.id", Map.class)
                .setParameter("tenant", empresaId).setParameter("project", projetoId).setMaxResults(200).getResultList()
                .stream().<Map<String, Object>>map(row -> new LinkedHashMap<String, Object>(row)).toList();
    }

    @Override @Transactional
    public void copiarEquipe(long empresaId, long usuarioId, long projetoId, long equipeId) {
        var target = project(empresaId, projetoId); em.lock(target, LockModeType.PESSIMISTIC_WRITE);
        var team = em.createQuery("select e from EquipeTrabalhoEntity e join ProjetoObraEntity p on p.id=e.projetoObraId where e.id=:id and p.empresaId=:tenant and p.id<>:project and p.arquivado=false and e.arquivado=false", EquipeTrabalhoEntity.class)
                .setParameter("id", equipeId).setParameter("project", projetoId).setParameter("tenant", empresaId).getResultStream().findFirst()
                .orElseThrow(() -> missing("Equipe não encontrada nesta empresa."));
        long duplicate = em.createQuery("select count(e) from EquipeTrabalhoEntity e where e.projetoObraId=:project and e.arquivado=false and e.nomeEquipe=:nome", Long.class)
                .setParameter("project", projetoId).setParameter("nome", team.getNomeEquipe()).getSingleResult();
        if (duplicate > 0) throw conflict("Já existe uma equipe com esse nome nesta obra.");
        operations.createTeam(projetoId, team.getLiderEncarregadoId(), team.getNomeEquipe(), team.getEspecialidade(), team.getQuantidadeOperarios(), usuarioId);
    }

    @Override @Transactional
    public void adicionarMaterial(long empresaId, long usuarioId, long projetoId, MaterialPlanejado request) {
        var target = project(empresaId, projetoId); em.lock(target, LockModeType.PESSIMISTIC_WRITE);
        if (count("select count(e) from MaterialPlanejadoObraEntity e where e.projetoObraId=:project", empresaId, projetoId) >= 100) throw conflict("A lista já contém 100 materiais.");
        var item = new MaterialPlanejadoObraEntity(projetoId, request.nome().trim(), request.quantidade(), request.unidade().trim());
        em.persist(item); operations.audit("PLANEJAR_MATERIAL", "material_planejado_obra", item.getId(), usuarioId);
    }

    @Override @Transactional
    public void editarMaterial(long empresaId, long usuarioId, long projetoId, long materialId, MaterialPlanejado request) {
        project(empresaId, projetoId);
        var item = em.find(MaterialPlanejadoObraEntity.class, materialId, LockModeType.PESSIMISTIC_WRITE);
        if (item == null || !Long.valueOf(projetoId).equals(item.getProjetoObraId())) throw missing("Material planejado não encontrado nesta obra.");
        item.atualizar(request.nome().trim(), request.quantidade(), request.unidade().trim());
        operations.audit("EDITAR_MATERIAL_PLANEJADO", "material_planejado_obra", materialId, usuarioId);
    }

    @Override @Transactional
    public void editarUnidadeCliente(long empresaId, long usuarioId, long projetoId, long acessoId, long unidadeId) {
        var target = project(empresaId, projetoId); em.lock(target, LockModeType.PESSIMISTIC_WRITE);
        var access = em.find(AcessoExternoEntity.class, acessoId, LockModeType.PESSIMISTIC_WRITE);
        if (access == null || !Long.valueOf(empresaId).equals(access.getEmpresaId()) || !Long.valueOf(projetoId).equals(access.getProjetoObraId()) || !"CLIENTE".equals(access.getPerfil())) throw missing("Acesso de cliente não encontrado nesta obra.");
        var unit = em.find(UnidadeImobiliariaEntity.class, unidadeId);
        if (unit == null || !Long.valueOf(projetoId).equals(unit.getProjetoObraId())) throw invalid("Selecione uma unidade desta obra.");
        long duplicate = em.createQuery("select count(e) from AcessoExternoEntity e where e.empresaId=:tenant and e.projetoObraId=:project and e.usuarioId=:usuario and e.perfil='CLIENTE' and e.unidadeImobiliariaId=:unidade and e.id<>:id", Long.class)
                .setParameter("tenant", empresaId).setParameter("project", projetoId).setParameter("usuario", access.getUsuarioId()).setParameter("unidade", unidadeId).setParameter("id", acessoId).getSingleResult();
        if (duplicate > 0) throw conflict("Este cliente já tem acesso a essa unidade.");
        access.setUnidadeImobiliariaId(unidadeId); operations.audit("EDITAR_ACESSO_CLIENTE", "acesso_externo", acessoId, usuarioId);
    }

    @Override @Transactional(readOnly = true)
    public String resolverCep(long empresaId, long projetoId, String cep) { project(empresaId, projetoId); return stores.resolverCep(cep); }

    @Override @Transactional(readOnly = true)
    public List<Map<String, Object>> buscarLojas(long empresaId, long projetoId, long materialId, String cep) throws java.io.IOException, InterruptedException {
        project(empresaId, projetoId);
        var item = em.find(MaterialPlanejadoObraEntity.class, materialId);
        if (item == null || !Long.valueOf(projetoId).equals(item.getProjetoObraId())) throw missing("Material planejado não encontrado nesta obra.");
        return stores.buscar(item.getNome(), cep.trim()).stream().map(this::toMap).toList();
    }

    @Override @Transactional(readOnly = true)
    public Map<String, Object> opcoes(long empresaId, long projetoId) {
        project(empresaId, projetoId);
        var employees = em.createQuery("select f.id,f.nome,f.projetoObraId,f.equipeId from RhFuncionarioEntity f where f.empresaId=:tenant and f.situacao='ATIVO' and (f.projetoObraId is null or f.projetoObraId=:project) order by f.nome", Object[].class)
                .setParameter("tenant", empresaId).setParameter("project", projetoId).setMaxResults(500).getResultList();
        var teams = em.createQuery("select e.id,e.nomeEquipe from EquipeTrabalhoEntity e where e.projetoObraId=:project and e.arquivado=false order by e.nomeEquipe", Object[].class)
                .setParameter("project", projetoId).getResultList();
        return Map.of("funcionarios", employees.stream().map(f -> Map.of("id", f[0], "nome", f[1], "vinculado", Long.valueOf(projetoId).equals(f[2]), "equipeId", f[3] == null ? 0L : f[3])).toList(),
                "equipes", teams.stream().map(t -> Map.of("id", t[0], "nome", t[1])).toList());
    }

    @Override @Transactional
    public int atribuir(long empresaId, long usuarioId, long projetoId, Long equipeId, List<FuncionarioAtribuicao> assignments, String motivo) {
        var project = project(empresaId, projetoId); em.lock(project, LockModeType.PESSIMISTIC_WRITE);
        if (equipeId != null) requireTeam(projetoId, equipeId, "A equipe precisa pertencer a esta obra.");
        int updated = 0;
        for (var assignment : assignments) {
            var employee = em.find(RhFuncionarioEntity.class, assignment.funcionarioId(), LockModeType.PESSIMISTIC_WRITE);
            if (employee == null || !Long.valueOf(empresaId).equals(employee.getEmpresaId())) throw missing("Funcionário não encontrado nesta empresa.");
            if (!"ATIVO".equals(employee.getSituacao())) throw conflict("Somente funcionários ativos podem ser vinculados.");
            if (employee.getProjetoObraId() != null && !Long.valueOf(projetoId).equals(employee.getProjetoObraId())) throw conflict("Funcionário já está alocado a outra obra; o RH precisa resolver a transferência.");
            Long selectedTeam = assignment.equipeId() != null ? assignment.equipeId() : equipeId;
            if (selectedTeam != null) requireTeam(projetoId, selectedTeam, "A equipe precisa pertencer a esta obra.");
            Long oldProject = employee.getProjetoObraId(), oldTeam = employee.getEquipeId();
            var before = rhHistory.snapshot(dadosHistorico(employee)); employee.setProjetoObraId(projetoId); if (selectedTeam != null) employee.setEquipeId(selectedTeam);
            rhHistory.record(dadosHistorico(employee), before, usuarioId, motivo); updated++;
            if (!Objects.equals(oldProject, employee.getProjetoObraId()) || !Objects.equals(oldTeam, employee.getEquipeId())) {
                var team = employee.getEquipeId() == null ? null : em.find(EquipeTrabalhoEntity.class, employee.getEquipeId());
                String label = team == null ? "" : " na equipe " + team.getNomeEquipe();
                String message = "Funcionário " + employee.getNome() + " vinculado" + label + " ao projeto " + project.getNome() + ".";
                String eventKey = "rh:vinculo:" + employee.getId() + ":" + UUID.randomUUID();
                notifications.notifyProject(projetoId, usuarioId, eventKey, message, Set.of("SUPER_ADMIN", "RH", "GERENTE_OBRA", "ENGENHEIRO", "MESTRE_OBRA"));
                if (employee.getUsuarioId() != null && !employee.getUsuarioId().equals(usuarioId)) notifications.sendOnce(employee.getUsuarioId(), eventKey + ":funcionario", "Você foi vinculado" + label + " ao projeto " + project.getNome() + ".");
            }
        }
        em.persist(LogAuditoriaEntity.builder().empresaId(empresaId).usuarioId(usuarioId).acao("VINCULAR_RESPONSAVEIS_OBRA").entidadeAfetada("projeto_obra").entidadeId(project.getId()).build());
        return updated;
    }

    @Override @Transactional
    public void dispensar(long empresaId, long usuarioId, long projetoId, String etapa, String justificativa) {
        var project = project(empresaId, projetoId); em.lock(project, LockModeType.PESSIMISTIC_WRITE);
        var rows = em.createQuery("select e from ProjetoConfiguracaoEtapaEntity e where e.empresaId=:tenant and e.projetoObraId=:project and e.etapa=:step", ProjetoConfiguracaoEtapaEntity.class)
                .setParameter("tenant", empresaId).setParameter("project", projetoId).setParameter("step", etapa).setLockMode(LockModeType.PESSIMISTIC_WRITE).getResultList();
        var entity = rows.isEmpty() ? new ProjetoConfiguracaoEtapaEntity() : rows.get(0);
        entity.setEmpresaId(empresaId); entity.setProjetoObraId(projetoId); entity.setEtapa(etapa); entity.setJustificativa(justificativa.trim()); entity.setUsuarioId(usuarioId);
        if (rows.isEmpty()) em.persist(entity);
        em.persist(LogAuditoriaEntity.builder().empresaId(empresaId).usuarioId(usuarioId).acao("DISPENSAR_ETAPA_CONFIGURACAO").entidadeAfetada("projeto_configuracao_etapa").entidadeId(projetoId).build());
    }

    private ProjetoObraEntity project(long empresaId, long id) {
        return em.createQuery("select p from ProjetoObraEntity p where p.id=:id and p.empresaId=:tenant", ProjetoObraEntity.class)
                .setParameter("id", id).setParameter("tenant", empresaId).getResultStream().findFirst().orElseThrow(() -> missing("Obra não encontrada nesta empresa."));
    }
    private long count(String jpql, long empresaId, long projectId) {
        var query = em.createQuery(jpql, Long.class).setParameter("project", projectId);
        if (query.getParameters().stream().anyMatch(parameter -> "tenant".equals(parameter.getName()))) query.setParameter("tenant", empresaId);
        return query.getSingleResult();
    }
    private void requireTeam(long projetoId, long equipeId, String message) {
        var team = em.find(EquipeTrabalhoEntity.class, equipeId);
        if (team == null || !Long.valueOf(projetoId).equals(team.getProjetoObraId())) throw invalid(message);
    }
    private boolean hasDrawing(String value) {
        try { JsonNode doc = mapper.readTree(value); return doc.path("elementos").isArray() && !doc.path("elementos").isEmpty(); }
        catch (Exception e) { return false; }
    }
    private Map<String, Object> toMap(Object value) { return mapper.convertValue(value, new TypeReference<>() { }); }
    private ConfiguracaoProjetoException missing(String message) { return new ConfiguracaoProjetoException(ConfiguracaoProjetoException.Codigo.NAO_ENCONTRADO, message); }
    private ConfiguracaoProjetoException invalid(String message) { return new ConfiguracaoProjetoException(ConfiguracaoProjetoException.Codigo.INVALIDO, message); }
    private ConfiguracaoProjetoException conflict(String message) { return new ConfiguracaoProjetoException(ConfiguracaoProjetoException.Codigo.CONFLITO, message); }
}
