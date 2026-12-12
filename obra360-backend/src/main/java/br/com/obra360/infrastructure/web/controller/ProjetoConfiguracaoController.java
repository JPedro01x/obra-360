package br.com.obra360.infrastructure.web.controller;

import static br.com.obra360.infrastructure.persistence.adapter.FuncionarioHistoricoMapper.dadosHistorico;

import br.com.obra360.domain.entity.*;
import br.com.obra360.infrastructure.security.TenantContext;
import br.com.obra360.application.service.RhHistoricoService;
import br.com.obra360.application.service.OperacaoService;
import br.com.obra360.application.service.LojaMaterialService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import java.util.*;

@RestController @RequestMapping("/api/v1/workspace/projetos") @RequiredArgsConstructor
@Transactional(readOnly=true)
@PreAuthorize("hasAnyRole('SUPER_ADMIN','GERENTE_OBRA','ENGENHEIRO','ARQUITETO','MESTRE_OBRA','ALMOXARIFE','INCORPORADOR')")
public class ProjetoConfiguracaoController {
    private static final Set<String> WAIVABLE_STEPS=Set.of("materiais","planta2d","cliente");
    private final EntityManager em;
    private final RhHistoricoService rhHistory;
    private final ObjectMapper mapper;
    private final OperacaoService operations;
    private final LojaMaterialService lojas;
    private final br.com.obra360.application.service.NotificacaoService notifications;

    private Long tenant(){return TenantContext.getCurrentTenant();}
    private ProjetoObraEntity project(Long id){
        var rows=em.createQuery("select p from ProjetoObraEntity p where p.id=:id and p.empresaId=:tenant",ProjetoObraEntity.class)
            .setParameter("id",id).setParameter("tenant",tenant()).getResultList();
        if(rows.isEmpty())throw new ResponseStatusException(HttpStatus.NOT_FOUND,"Obra não encontrada nesta empresa.");
        return rows.get(0);
    }
    private long count(String jpql, Long id) {
        var query = em.createQuery(jpql, Long.class).setParameter("project", id);
        if (query.getParameters().stream().anyMatch(parameter -> "tenant".equals(parameter.getName()))) {
            query.setParameter("tenant", tenant());
        }
        return query.getSingleResult();
    }

    @GetMapping("/{id}/configuracao")
    public Map<String,Object> summary(@PathVariable Long id, Authentication auth){
        var project=project(id);
        long staff=count("select count(f) from RhFuncionarioEntity f where f.empresaId=:tenant and f.projetoObraId=:project and f.situacao='ATIVO'",id);
        long engineer=em.createQuery("select count(u) from UsuarioEntity u where u.id=:id and u.empresaId=:tenant and u.ativo=true",Long.class)
            .setParameter("id",project.getEngenheiroResponsavelId()).setParameter("tenant",tenant()).getSingleResult();
        long engineerLinked=em.createQuery("select count(f) from RhFuncionarioEntity f where f.empresaId=:tenant and f.projetoObraId=:project and f.usuarioId=:engineerId and f.situacao='ATIVO'",Long.class)
            .setParameter("tenant",tenant()).setParameter("project",id).setParameter("engineerId",project.getEngenheiroResponsavelId()).getSingleResult();
        if(engineer>0&&engineerLinked==0)staff++;
        long teams=count("select count(e) from EquipeTrabalhoEntity e where e.projetoObraId=:project and e.arquivado=false",id);
        var planned = em.createQuery("from MaterialPlanejadoObraEntity e where e.projetoObraId=:project order by e.id", MaterialPlanejadoObraEntity.class)
            .setParameter("project", id).getResultList();
        long stages=count("select count(e) from EtapaCronogramaEntity e where e.projetoObraId=:project",id);
        var models=em.createQuery("select e.documento from ModeloObraEntity e where e.empresaId=:tenant and e.projetoObraId=:project and e.arquivado=false",String.class)
            .setParameter("tenant",tenant()).setParameter("project",id).getResultList();
        long drawings=models.stream().filter(this::hasDrawing).count();
        long clients=count("select count(a) from AcessoExternoEntity a where a.empresaId=:tenant and a.projetoObraId=:project and a.perfil='CLIENTE' and a.unidadeImobiliariaId in (select u.id from UnidadeImobiliariaEntity u where u.projetoObraId=:project)",id);
        var exemptions=em.createQuery("select e from ProjetoConfiguracaoEtapaEntity e where e.empresaId=:tenant and e.projetoObraId=:project",ProjetoConfiguracaoEtapaEntity.class)
            .setParameter("tenant",tenant()).setParameter("project",id).getResultList();
        Map<String,ProjetoConfiguracaoEtapaEntity> byStep=new HashMap<>();exemptions.forEach(e->byStep.put(e.getEtapa(),e));
        Map<String,Long> quantities=Map.of("responsaveis",staff,"equipe",teams,"materiais",(long) planned.size(),"cronograma",stages,"planta2d",drawings,"cliente",clients);
        List<Map<String,Object>> steps=new ArrayList<>();
        for(String key:List.of("responsaveis","equipe","materiais","cronograma","planta2d","cliente")){
            long n=quantities.get(key);var exemption=byStep.get(key);
            var row=new LinkedHashMap<String,Object>();row.put("etapa",key);row.put("status",n>0?"CONCLUIDA":exemption!=null?"NAO_SE_APLICA":"PENDENTE");row.put("quantidade",n);
            if(exemption!=null)row.put("motivoDispensa",exemption.getJustificativa());steps.add(row);
        }
        var schedule = em.createQuery("from EtapaCronogramaEntity e where e.projetoObraId=:project order by e.ordemExecucao, e.id", EtapaCronogramaEntity.class)
            .setParameter("project", id).setMaxResults(100).getResultList();
        var result = new LinkedHashMap<String,Object>();
        result.put("projetoObraId", id);
        result.put("etapas", steps);
        result.put("inicio", project.getDataInicio());
        result.put("entrega", project.getDataPrevisaoFim());
        result.put("cronograma", schedule);
        result.put("materiais", planned);
        result.put("equipes", em.createQuery("from EquipeTrabalhoEntity e where e.projetoObraId=:project and e.arquivado=false order by e.nomeEquipe, e.id", EquipeTrabalhoEntity.class)
            .setParameter("project", id).setMaxResults(100).getResultList());
        if (auth.getAuthorities().stream().anyMatch(authority -> Set.of("ROLE_SUPER_ADMIN", "ROLE_GERENTE_OBRA", "ROLE_ENGENHEIRO", "ROLE_ARQUITETO", "ROLE_MESTRE_OBRA", "ROLE_INCORPORADOR").contains(authority.getAuthority()))) {
            result.put("modelos", em.createQuery("select new map(e.id as id, e.nome as nome) from ModeloObraEntity e where e.empresaId=:tenant and e.projetoObraId=:project and e.arquivado=false order by e.id", Map.class)
                .setParameter("tenant", tenant()).setParameter("project", id).setMaxResults(100).getResultList());
        }
        if (auth.getAuthorities().stream().anyMatch(authority -> authority.getAuthority().equals("ROLE_SUPER_ADMIN"))) {
            result.put("clientes", em.createQuery("select new map(a.id as id, u.nome as nome, unit.codigoUnidade as unidade, unit.id as unidadeId) from AcessoExternoEntity a join UsuarioEntity u on u.id=a.usuarioId and u.empresaId=a.empresaId join UnidadeImobiliariaEntity unit on unit.id=a.unidadeImobiliariaId and unit.projetoObraId=a.projetoObraId where a.empresaId=:tenant and a.projetoObraId=:project and a.perfil='CLIENTE' order by u.nome, a.id", Map.class)
                .setParameter("tenant", tenant()).setParameter("project", id).setMaxResults(100).getResultList());
        }
        return result;
    }

    @GetMapping("/{id}/configuracao/equipes-disponiveis")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','GERENTE_OBRA','ENGENHEIRO','MESTRE_OBRA')")
    public List<Map> availableTeams(@PathVariable Long id) {
        project(id);
        return em.createQuery("select new map(e.id as id, e.nomeEquipe as nome, p.nome as obra) from EquipeTrabalhoEntity e join ProjetoObraEntity p on p.id=e.projetoObraId where p.empresaId=:tenant and p.id<>:project and p.arquivado=false and e.arquivado=false order by e.nomeEquipe,e.id", Map.class)
            .setParameter("tenant", tenant()).setParameter("project", id).setMaxResults(200).getResultList();
    }

    @PostMapping("/{id}/configuracao/equipes/{equipeId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Transactional
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','GERENTE_OBRA','ENGENHEIRO','MESTRE_OBRA')")
    public void copyTeam(@PathVariable Long id, @PathVariable Long equipeId, Authentication auth) {
        var target = project(id);
        em.lock(target, LockModeType.PESSIMISTIC_WRITE);
        var team = em.createQuery("select e from EquipeTrabalhoEntity e join ProjetoObraEntity p on p.id=e.projetoObraId where e.id=:id and p.empresaId=:tenant and p.id<>:project and p.arquivado=false and e.arquivado=false", EquipeTrabalhoEntity.class)
            .setParameter("id", equipeId).setParameter("project", id).setParameter("tenant", tenant())
            .getResultList().stream().findFirst().orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        var duplicate = em.createQuery("select count(e) from EquipeTrabalhoEntity e where e.projetoObraId=:project and e.arquivado=false and e.nomeEquipe=:nome", Long.class)
            .setParameter("project", id).setParameter("nome", team.getNomeEquipe()).getSingleResult();
        if (duplicate > 0) throw new ResponseStatusException(HttpStatus.CONFLICT, "Já existe uma equipe com esse nome nesta obra.");
        operations.createTeam(id, team.getLiderEncarregadoId(), team.getNomeEquipe(), team.getEspecialidade(), team.getQuantidadeOperarios(), Long.valueOf(auth.getName()));
    }

    @PostMapping("/{id}/configuracao/materiais")
    @ResponseStatus(HttpStatus.CREATED)
    @Transactional
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','GERENTE_OBRA','ENGENHEIRO','ALMOXARIFE')")
    public void addMaterial(@PathVariable Long id, @Valid @RequestBody PlannedMaterial request, Authentication auth) {
        var target = project(id);
        em.lock(target, LockModeType.PESSIMISTIC_WRITE);
        if (count("select count(e) from MaterialPlanejadoObraEntity e where e.projetoObraId=:project", id) >= 100)
            throw new ResponseStatusException(HttpStatus.CONFLICT, "A lista já contém 100 materiais.");
        var item = new MaterialPlanejadoObraEntity(id, request.nome().trim(), request.quantidade(), request.unidade().trim());
        em.persist(item);
        operations.audit("PLANEJAR_MATERIAL", "material_planejado_obra", item.getId(), Long.valueOf(auth.getName()));
    }

    @PutMapping("/{id}/configuracao/materiais/{materialId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Transactional
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','GERENTE_OBRA','ENGENHEIRO','ALMOXARIFE')")
    public void editMaterial(@PathVariable Long id, @PathVariable Long materialId,
            @Valid @RequestBody PlannedMaterial request, Authentication auth) {
        project(id);
        var item = em.find(MaterialPlanejadoObraEntity.class, materialId, LockModeType.PESSIMISTIC_WRITE);
        if (item == null || !id.equals(item.getProjetoObraId())) throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        item.atualizar(request.nome().trim(), request.quantidade(), request.unidade().trim());
        operations.audit("EDITAR_MATERIAL_PLANEJADO", "material_planejado_obra", materialId, Long.valueOf(auth.getName()));
    }

    @PutMapping("/{id}/configuracao/clientes/{acessoId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Transactional
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public void editClientUnit(@PathVariable Long id, @PathVariable Long acessoId,
            @Valid @RequestBody ClientUnit request, Authentication auth) {
        var target = project(id);
        em.lock(target, LockModeType.PESSIMISTIC_WRITE);
        var access = em.find(AcessoExternoEntity.class, acessoId, LockModeType.PESSIMISTIC_WRITE);
        if (access == null || !tenant().equals(access.getEmpresaId()) || !id.equals(access.getProjetoObraId()) || !"CLIENTE".equals(access.getPerfil()))
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        var unit = em.find(UnidadeImobiliariaEntity.class, request.unidadeImobiliariaId());
        if (unit == null || !id.equals(unit.getProjetoObraId()))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Selecione uma unidade desta obra.");
        long duplicates = em.createQuery("select count(e) from AcessoExternoEntity e where e.empresaId=:tenant and e.projetoObraId=:project and e.usuarioId=:usuario and e.perfil='CLIENTE' and e.unidadeImobiliariaId=:unidade and e.id<>:id", Long.class)
            .setParameter("tenant", tenant()).setParameter("project", id).setParameter("usuario", access.getUsuarioId())
            .setParameter("unidade", unit.getId()).setParameter("id", acessoId).getSingleResult();
        if (duplicates > 0) throw new ResponseStatusException(HttpStatus.CONFLICT, "Este cliente já tem acesso a essa unidade.");
        access.setUnidadeImobiliariaId(unit.getId());
        operations.audit("EDITAR_ACESSO_CLIENTE", "acesso_externo", acessoId, Long.valueOf(auth.getName()));
    }

    public record ClientUnit(@NotNull @Positive Long unidadeImobiliariaId) {}

    @GetMapping("/{id}/configuracao/cep/{cep}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','GERENTE_OBRA','ENGENHEIRO','ALMOXARIFE')")
    public Map<String, String> resolveCep(@PathVariable Long id, @PathVariable String cep) {
        project(id);
        return Map.of("localidade", lojas.resolverCep(cep));
    }

    @PostMapping("/{id}/configuracao/materiais/{materialId}/lojas")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','GERENTE_OBRA','ENGENHEIRO','ALMOXARIFE')")
    public List<LojaMaterialService.Loja> findStores(@PathVariable Long id, @PathVariable Long materialId,
            @Valid @RequestBody StoreSearch request) throws java.io.IOException, InterruptedException {
        project(id);
        var item = em.find(MaterialPlanejadoObraEntity.class, materialId);
        if (item == null || !id.equals(item.getProjetoObraId())) throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        return lojas.buscar(item.getNome(), request.cep().trim());
    }

    public record PlannedMaterial(@NotBlank @Size(max=120) String nome,
        @NotNull @DecimalMin("0.001") @Digits(integer=12,fraction=3) java.math.BigDecimal quantidade,
        @NotBlank @Size(max=24) String unidade) {}
    public record StoreSearch(@NotBlank @Pattern(regexp="[0-9]{5}-?[0-9]{3}") String cep) {}

    @GetMapping("/{id}/configuracao/opcoes")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','GERENTE_OBRA','ENGENHEIRO','INCORPORADOR')")
    public Map<String,Object> options(@PathVariable Long id){
        project(id);
        var employees=em.createQuery("select f.id,f.nome,f.projetoObraId,f.equipeId from RhFuncionarioEntity f where f.empresaId=:tenant and f.situacao='ATIVO' and (f.projetoObraId is null or f.projetoObraId=:project) order by f.nome",Object[].class)
            .setParameter("tenant",tenant()).setParameter("project",id).setMaxResults(500).getResultList();
        var teams=em.createQuery("select e.id,e.nomeEquipe from EquipeTrabalhoEntity e where e.projetoObraId=:project and e.arquivado=false order by e.nomeEquipe",Object[].class)
            .setParameter("project",id).getResultList();
        return Map.of("funcionarios",employees.stream().map(f->Map.of("id",f[0],"nome",f[1],"vinculado",id.equals(f[2]),"equipeId",f[3]==null?0L:f[3])).toList(),
            "equipes",teams.stream().map(t->Map.of("id",t[0],"nome",t[1])).toList());
    }
    private boolean hasDrawing(String value){
        try{JsonNode doc=mapper.readTree(value);return doc.path("elementos").isArray()&&!doc.path("elementos").isEmpty();}
        catch(Exception ignored){return false;}
    }

    @PutMapping("/{id}/responsaveis") @Transactional
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','GERENTE_OBRA','ENGENHEIRO','INCORPORADOR')")
    public Map<String,Object> assign(@PathVariable Long id,@Valid @RequestBody AssignmentRequest r,Authentication auth){
        var project=project(id);Long actor=Long.valueOf(auth.getName());
        if(r.equipeId()!=null){var team=em.find(EquipeTrabalhoEntity.class,r.equipeId());if(team==null||!id.equals(team.getProjetoObraId()))throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"A equipe precisa pertencer a esta obra.");}
        Set<Long> seen=new HashSet<>();int updated=0;
        for(var entry:r.funcionarios()){
            if(!seen.add(entry.funcionarioId()))throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Funcionário repetido na lista.");
            var employee=em.find(RhFuncionarioEntity.class,entry.funcionarioId(),LockModeType.PESSIMISTIC_WRITE);
            if(employee==null||!tenant().equals(employee.getEmpresaId()))throw new ResponseStatusException(HttpStatus.NOT_FOUND,"Funcionário não encontrado nesta empresa.");
            if(!"ATIVO".equals(employee.getSituacao()))throw new ResponseStatusException(HttpStatus.CONFLICT,"Somente funcionários ativos podem ser vinculados.");
            if(employee.getProjetoObraId()!=null&&!id.equals(employee.getProjetoObraId()))throw new ResponseStatusException(HttpStatus.CONFLICT,"Funcionário já está alocado a outra obra; o RH precisa resolver a transferência.");
            Long selectedTeam=entry.equipeId()!=null?entry.equipeId():r.equipeId();
            if(selectedTeam!=null){var employeeTeam=em.find(EquipeTrabalhoEntity.class,selectedTeam);if(employeeTeam==null||!id.equals(employeeTeam.getProjetoObraId()))throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"A equipe precisa pertencer a esta obra.");}
            Long previousProjectId=employee.getProjetoObraId();
            Long previousTeamId=employee.getEquipeId();
            var before=rhHistory.snapshot(dadosHistorico(employee));employee.setProjetoObraId(id);if(selectedTeam!=null)employee.setEquipeId(selectedTeam);
            rhHistory.record(dadosHistorico(employee),before,actor,r.motivo());updated++;
            if(!Objects.equals(previousProjectId,employee.getProjetoObraId()) || !Objects.equals(previousTeamId,employee.getEquipeId())) {
                var team=employee.getEquipeId()==null?null:em.find(EquipeTrabalhoEntity.class,employee.getEquipeId());
                String teamLabel=team==null?"":" na equipe "+team.getNomeEquipe();
                String message="Funcionário "+employee.getNome()+" vinculado"+teamLabel+" ao projeto "+project.getNome()+".";
                String eventKey="rh:vinculo:"+employee.getId()+":"+UUID.randomUUID();
                notifications.notifyProject(id,actor,eventKey,message,Set.of("SUPER_ADMIN","RH","GERENTE_OBRA","ENGENHEIRO","MESTRE_OBRA"));
                if(employee.getUsuarioId()!=null && !employee.getUsuarioId().equals(actor)) notifications.sendOnce(employee.getUsuarioId(),eventKey+":funcionario","Você foi vinculado"+teamLabel+" ao projeto "+project.getNome()+".");
            }
        }
        em.persist(LogAuditoriaEntity.builder().empresaId(tenant()).usuarioId(actor).acao("VINCULAR_RESPONSAVEIS_OBRA").entidadeAfetada("projeto_obra").entidadeId(project.getId()).build());
        return Map.of("vinculados",updated);
    }

    @PutMapping("/{id}/configuracao/{etapa}/dispensa") @Transactional
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','GERENTE_OBRA','ENGENHEIRO','INCORPORADOR')")
    public Map<String,Object> waive(@PathVariable Long id,@PathVariable String etapa,@Valid @RequestBody WaiverRequest r,Authentication auth){
        project(id);if(!WAIVABLE_STEPS.contains(etapa))throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Esta etapa é necessária e não pode ser dispensada.");
        var rows=em.createQuery("select e from ProjetoConfiguracaoEtapaEntity e where e.empresaId=:tenant and e.projetoObraId=:project and e.etapa=:step",ProjetoConfiguracaoEtapaEntity.class)
            .setParameter("tenant",tenant()).setParameter("project",id).setParameter("step",etapa).getResultList();
        var e=rows.isEmpty()?new ProjetoConfiguracaoEtapaEntity():rows.get(0);e.setEmpresaId(tenant());e.setProjetoObraId(id);e.setEtapa(etapa);e.setJustificativa(r.justificativa().trim());e.setUsuarioId(Long.valueOf(auth.getName()));
        if(rows.isEmpty())em.persist(e);
        em.persist(LogAuditoriaEntity.builder().empresaId(tenant()).usuarioId(Long.valueOf(auth.getName())).acao("DISPENSAR_ETAPA_CONFIGURACAO").entidadeAfetada("projeto_configuracao_etapa").entidadeId(id).build());
        return Map.of("etapa",etapa,"status","NAO_SE_APLICA");
    }
    public record EmployeeAssignment(@NotNull @Positive Long funcionarioId,@Positive Long equipeId){}
    public record AssignmentRequest(@Positive Long equipeId,@NotEmpty @Size(max=500) List<@Valid EmployeeAssignment> funcionarios,@NotBlank @Size(max=500) String motivo){}
    public record WaiverRequest(@NotBlank @Size(min=5,max=300) String justificativa){}
}
