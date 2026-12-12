package br.com.obra360.infrastructure.web.controller;

import br.com.obra360.domain.entity.*;
import br.com.obra360.application.service.HistoricoAtividadesService;
import br.com.obra360.infrastructure.security.TenantContext;
import jakarta.persistence.EntityManager;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.BeanWrapperImpl;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.*;

/** Database-backed operations. No fixtures or cross-organization queries. */
@RestController
@RequestMapping("/api/v1/workspace")
@RequiredArgsConstructor
@Transactional(readOnly = true)
@PreAuthorize("hasAnyRole('SUPER_ADMIN','GERENTE_OBRA','ENGENHEIRO','ARQUITETO','MESTRE_OBRA','ALMOXARIFE','FINANCEIRO','AUDITOR','INCORPORADOR')")
public class WorkspaceController {
    private final EntityManager em;
    private final br.com.obra360.application.service.LicencaService licenca;
    private final br.com.obra360.application.service.PlanningDates dates;
    private final br.com.obra360.application.service.DetalhesCadastroService details;
    private final HistoricoAtividadesService history;
    private final br.com.obra360.application.service.NotificacaoService notifications;
    private static final String PROJECT_SCOPE = "e.projetoObraId in (select p.id from ProjetoObraEntity p where p.empresaId = :tenant)";
    private static final Map<String, String> QUERIES = Map.ofEntries(
        Map.entry("acessos", "from AcessoExternoEntity e where e.empresaId = :tenant"),
        Map.entry("fornecedores", "from FornecedorB2BEntity e where e.arquivado = false and e.empresaId = :tenant"),
        Map.entry("movimentacoes", "from MovimentacaoEstoqueEntity e where e.itemEstoqueId in (select i.id from ItemEstoqueEntity i where i.empresaId = :tenant)"),
        Map.entry("consumos", "from ConsumoOrdemEntity e where e.itemEstoqueId in (select i.id from ItemEstoqueEntity i where i.empresaId = :tenant)"),
        Map.entry("usuarios", "from UsuarioEntity e where e.empresaId = :tenant"),
        Map.entry("projetos", "from ProjetoObraEntity e where e.arquivado = false and e.empresaId = :tenant"),
        Map.entry("estoque", "from ItemEstoqueEntity e where e.arquivado = false and e.empresaId = :tenant and " + PROJECT_SCOPE),
        Map.entry("documentos", "from DocumentoProjetoEntity e where e.arquivado = false and " + PROJECT_SCOPE),
        Map.entry("cronograma", "from EtapaCronogramaEntity e where " + PROJECT_SCOPE),
        Map.entry("qualidade", "from OcorrenciaQualidadeEntity e where " + PROJECT_SCOPE),
        Map.entry("equipes", "from EquipeTrabalhoEntity e where e.arquivado = false and " + PROJECT_SCOPE),
        Map.entry("unidades", "from UnidadeImobiliariaEntity e where " + PROJECT_SCOPE),
        Map.entry("contratos", "from ContratoServicoEntity e where e.empresaId = :tenant and " + PROJECT_SCOPE),
        Map.entry("cotacoes", "from CotacaoB2BEntity e where e.empresaId = :tenant"),
        Map.entry("compras", "from RequisicaoCompraEntity e where e.empresaId = :tenant"),
        Map.entry("coberturas", "from CoberturaGarantiaEntity e where e.empresaId = :tenant"),
        Map.entry("auditoria", "from LogAuditoriaEntity e where e.empresaId = :tenant"),
        Map.entry("ordens", "from SolicitacaoServicoEntity e where e.contratoServicoId in (select c.id from ContratoServicoEntity c where c.empresaId = :tenant)"),
        Map.entry("garantias", "from GarantiaPosVendaEntity e where e.unidadeImobiliariaId in (select u.id from UnidadeImobiliariaEntity u where u.projetoObraId in (select p.id from ProjetoObraEntity p where p.empresaId = :tenant))")
    );
    /** Only fields required by the operational tables and their row actions. Keep credentials, storage locators and large payloads out of list responses. */
    private static final Map<String, List<String>> LIST_FIELDS = Map.ofEntries(
        Map.entry("acessos", List.of("usuarioId","perfil","projetoObraId","unidadeImobiliariaId","fornecedorB2bId")),
        Map.entry("fornecedores", List.of("razaoSocial","cnpj","categoriaFornecimento","statusHomologacao")),
        Map.entry("movimentacoes", List.of("itemEstoqueId","tipoMovimentacao","quantidade","valorTotal","ordemServicoId","dataMovimentacao")),
        Map.entry("consumos", List.of("ordemServicoId","itemEstoqueId","quantidadeUtilizada","custoTotalInsumo","dataConsumo")),
        Map.entry("usuarios", List.of("nome","email","perfil","ativo")),
        Map.entry("projetos", List.of("nome","areaTotalM2","vgvEstimado","dataInicio","dataPrevisaoFim")),
        Map.entry("estoque", List.of("sku","nome","quantidadeAtual","unidadeMedida","estoqueMinimo","custoUnitarioMedio")),
        Map.entry("documentos", List.of("projetoObraId","titulo","tipoDocumento","nomeArquivo","versao","dataCriacao")),
        Map.entry("cronograma", List.of("nomeEtapa","ordemExecucao","dataInicioPrevista","dataFimPrevista","percentualExecutado")),
        Map.entry("qualidade", List.of("titulo","normaRegulamentadora","grauSeveridade","statusPlanoAcao","dataCriacao")),
        Map.entry("equipes", List.of("nomeEquipe","especialidade","quantidadeOperarios","projetoObraId")),
        Map.entry("ordens", List.of("codigoProtocolo","descricao","statusOs","dataLimiteSla","exigeMaterial","justificativaAtraso","solicitanteEncerramentoId","aprovadorEncerramentoId")),
        Map.entry("contratos", List.of("numeroContrato","valorTotal","retencaoTecnicaPct","dataInicio","dataTermino","ativo")),
        Map.entry("cotacoes", List.of("codigoCotacao","valorProposta","prazoEntregaDias","statusCotacao","requisicaoCompraId","fornecedorB2bId")),
        Map.entry("compras", List.of("itemEstoqueId","quantidade","justificativa","status","cotacaoSelecionadaId","aprovadorGestaoId","aprovadorFinanceiroId","numeroPedido","dataRecebimento")),
        Map.entry("unidades", List.of("codigoUnidade","areaPrivativaM2","valorTabela","statusVenda")),
        Map.entry("coberturas", List.of("unidadeId","categoria","dataInicio","dataFim","descricao","ativo")),
        Map.entry("auditoria", List.of("acao","entidadeAfetada","entidadeId","usuarioId","dataHora")),
        Map.entry("garantias", List.of("codigoChamado","descricaoDefeito","categoriaDefeito","statusChamado","dataAbertura","situacaoCobertura","vistoriaEm","ordemServicoId"))
    );

    @GetMapping("/sessao")
    @PreAuthorize("isAuthenticated()")
    public Map<String, Object> session(Authentication auth) {
        UsuarioEntity user = em.find(UsuarioEntity.class, Long.valueOf(auth.getName()));
        EmpresaEntity company = em.find(EmpresaEntity.class, TenantContext.getCurrentTenant());
        if (company == null) throw new ResponseStatusException(HttpStatus.CONFLICT, "Empresa do usuário não encontrada.");
        return Map.of("id", user.getId(), "nome", user.getNome(), "email", user.getEmail(), "perfil", user.getPerfil(), "empresa", company,"exigeTrocaSenha",user.isExigeTrocaSenha(),"googleVinculado",user.getGoogleSubject()!=null);
    }

    private void checkResource(String resource, Authentication auth) {
        if (!QUERIES.containsKey(resource)) throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        if (resource.equals("compras") && auth.getAuthorities().stream().noneMatch(a -> Set.of("ROLE_SUPER_ADMIN","ROLE_GERENTE_OBRA","ROLE_FINANCEIRO","ROLE_INCORPORADOR","ROLE_AUDITOR","ROLE_ALMOXARIFE").contains(a.getAuthority())))
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        if (Set.of("usuarios","acessos").contains(resource) && auth.getAuthorities().stream().noneMatch(a -> a.getAuthority().equals("ROLE_SUPER_ADMIN"))) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }
        if (Set.of("auditoria", "contratos", "cotacoes", "unidades").contains(resource) &&
            auth.getAuthorities().stream().noneMatch(a -> Set.of("ROLE_SUPER_ADMIN", "ROLE_GERENTE_OBRA", "ROLE_FINANCEIRO", "ROLE_AUDITOR", "ROLE_INCORPORADOR").contains(a.getAuthority()))) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }
    }

    @GetMapping("/opcoes/{resource}")
    public List<Map<String,Object>> options(@PathVariable String resource,@RequestParam(defaultValue="") String q,
        @RequestParam(required=false) Long projetoObraId,@RequestParam(required=false) Long contratoServicoId,
        @RequestParam(required=false) Long ordemServicoId,Authentication auth) {
        if(resource.matches("propostas-[0-9]{1,18}")) {
            checkResource("cotacoes",auth);
            if(q.length()>100) throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
            var rows=em.createQuery("select c.id,f.razaoSocial,c.valorProposta,c.prazoEntregaDias from CotacaoB2BEntity c, FornecedorB2BEntity f where c.fornecedorB2bId=f.id and c.empresaId=:tenant and c.requisicaoCompraId=:id and lower(f.razaoSocial) like :q order by c.valorProposta",Object[].class)
                .setParameter("tenant",TenantContext.getCurrentTenant()).setParameter("id",Long.valueOf(resource.substring("propostas-".length())))
                .setParameter("q","%"+q.toLowerCase(Locale.ROOT)+"%").setMaxResults(100).getResultList();
            return rows.stream().map(r->Map.<String,Object>of("id",r[0],"nome",r[1]+" — R$ "+r[2]+" — "+r[3]+" dias")).toList();
        }
        Map<String,String[]> definitions=Map.of(
            "projetos",new String[]{"ProjetoObraEntity","nome","e.arquivado=false and e.empresaId=:tenant"},
            "equipes",new String[]{"EquipeTrabalhoEntity","nomeEquipe","e.arquivado=false and " + PROJECT_SCOPE},
            "estoque",new String[]{"ItemEstoqueEntity","nome","e.arquivado=false and e.empresaId=:tenant"},
            "contratos",new String[]{"ContratoServicoEntity","numeroContrato","e.empresaId=:tenant"},
            "fornecedores",new String[]{"FornecedorB2BEntity","razaoSocial","e.arquivado=false and e.empresaId=:tenant"},
            "usuarios",new String[]{"UsuarioEntity","nome","e.empresaId=:tenant and e.ativo=true"},
            "lideres",new String[]{"UsuarioEntity","nome","e.empresaId=:tenant and e.ativo=true and e.perfil in ('SUPER_ADMIN','GERENTE_OBRA','ENGENHEIRO','MESTRE_OBRA')"},
            "engenheiros",new String[]{"UsuarioEntity","nome","e.empresaId=:tenant and e.ativo=true and e.perfil in ('ENGENHEIRO','GERENTE_OBRA')"},
            "unidades",new String[]{"UnidadeImobiliariaEntity","codigoUnidade",PROJECT_SCOPE},
            "ordens",new String[]{"SolicitacaoServicoEntity","codigoProtocolo","e.contratoServicoId in (select c.id from ContratoServicoEntity c where c.empresaId=:tenant) and e.statusOs in ('ABERTO','EM_ANDAMENTO')"});
        String[] d=definitions.get(resource);
        if(d==null || q.length()>100) throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        Long tenant=TenantContext.getCurrentTenant();
        Long projectFilter=projetoObraId;
        if(contratoServicoId!=null) {
            if(!resource.equals("equipes") || contratoServicoId<1)throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
            var contract=em.find(ContratoServicoEntity.class,contratoServicoId);
            if(contract==null || !tenant.equals(contract.getEmpresaId()))throw new ResponseStatusException(HttpStatus.NOT_FOUND);
            if(projectFilter!=null && !projectFilter.equals(contract.getProjetoObraId()))throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
            projectFilter=contract.getProjetoObraId();
        }
        if(ordemServicoId!=null) {
            if(!resource.equals("estoque") || ordemServicoId<1)throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
            var order=em.find(SolicitacaoServicoEntity.class,ordemServicoId);
            var contract=order==null?null:em.find(ContratoServicoEntity.class,order.getContratoServicoId());
            if(contract==null || !tenant.equals(contract.getEmpresaId()))throw new ResponseStatusException(HttpStatus.NOT_FOUND);
            if(projectFilter!=null && !projectFilter.equals(contract.getProjetoObraId()))throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
            projectFilter=contract.getProjetoObraId();
        }
        boolean projectLinked=Set.of("equipes","estoque","contratos","unidades","ordens").contains(resource);
        if(projectFilter!=null) {
            if(!projectLinked || projectFilter<1)throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
            var project=em.find(ProjetoObraEntity.class,projectFilter);
            if(project==null || !tenant.equals(project.getEmpresaId()))throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
        String joins="";
        if(projectLinked) joins=resource.equals("ordens")
            ? " join ContratoServicoEntity c on c.id=e.contratoServicoId join ProjetoObraEntity p on p.id=c.projetoObraId"
            : " join ProjetoObraEntity p on p.id=e.projetoObraId";
        String columns=projectLinked?",p.id,p.nome":"";
        String extra=projectLinked?" and p.empresaId=:tenant":"";
        if(projectFilter!=null)extra+=" and p.id=:project";
        var query=em.createQuery("select e.id,e."+d[1]+columns+" from "+d[0]+" e"+joins+" where "+d[2]+extra+
            " and lower(e."+d[1]+") like :q order by e."+d[1],Object[].class)
            .setParameter("tenant",tenant).setParameter("q","%"+q.toLowerCase(Locale.ROOT)+"%").setMaxResults(100);
        if(projectFilter!=null)query.setParameter("project",projectFilter);
        return query.getResultList().stream().map(r->{
            var option=new LinkedHashMap<String,Object>();option.put("id",r[0]);option.put("nome",r[1]);
            if(projectLinked){option.put("projetoObraId",r[2]);option.put("empreendimento",r[3]);}
            return (Map<String,Object>)option;
        }).toList();
    }

    @GetMapping("/resumo")
    public Map<String,Object> summary() {
        Long tenant=TenantContext.getCurrentTenant();
        Long orders=em.createQuery("select count(e) "+QUERIES.get("ordens")+" and e.statusOs in ('ABERTO','EM_ANDAMENTO')",Long.class).setParameter("tenant",tenant).getSingleResult();
        Long late=em.createQuery("select count(e) "+QUERIES.get("ordens")+" and e.statusOs in ('ABERTO','EM_ANDAMENTO') and e.dataLimiteSla<:now",Long.class).setParameter("tenant",tenant).setParameter("now",java.time.OffsetDateTime.now()).getSingleResult();
        Long low=em.createQuery("select count(e) "+QUERIES.get("estoque")+" and e.quantidadeAtual<e.estoqueMinimo",Long.class).setParameter("tenant",tenant).getSingleResult();
        var cost=em.createQuery("select coalesce(sum(e.custoTotalInsumo),0) "+QUERIES.get("consumos"),BigDecimal.class).setParameter("tenant",tenant).getSingleResult();
        return Map.of("ordensAbertas",orders,"ordensAtrasadas",late,"materiaisAbaixoMinimo",low,"custoConsumido",cost);
    }

    @GetMapping("/detalhes/{resource}/{id}")
    public Map<String,Object> details(@PathVariable String resource,@PathVariable Long id,
        @RequestParam(defaultValue="") String secao,@RequestParam(defaultValue="0") int page,Authentication auth) {
        checkResource(resource,auth);
        if(id<1 || page<0 || page>100000 || secao.length()>40)throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        var rows=em.createQuery("select e "+QUERIES.get(resource)+" and e.id=:id")
            .setParameter("tenant",TenantContext.getCurrentTenant()).setParameter("id",id).getResultList();
        if(rows.isEmpty())throw new ResponseStatusException(HttpStatus.NOT_FOUND,"Cadastro não encontrado nesta empresa.");
        java.util.function.Predicate<String> readable=related->{
            try {checkResource(related,auth);return true;}
            catch(ResponseStatusException ex){if(ex.getStatusCode().value()==403)return false;throw ex;}
        };
        boolean models=auth.getAuthorities().stream().anyMatch(a->Set.of("ROLE_SUPER_ADMIN","ROLE_GERENTE_OBRA","ROLE_ENGENHEIRO","ROLE_ARQUITETO","ROLE_MESTRE_OBRA","ROLE_AUDITOR","ROLE_INCORPORADOR").contains(a.getAuthority()));
        return details.details(resource,rows.get(0),secao,page,readable,models);
    }

    @GetMapping("/registros/{resource:^(?!projetos$).+}")
    public Map<String, Object> list(@PathVariable String resource, @RequestParam(defaultValue = "0") int page,
                                    @RequestParam(defaultValue = "25") int size,
                                    @RequestParam(required = false) Long usuarioId,
                                    @RequestParam(required = false) String acao,
                                    @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) OffsetDateTime inicio,
                                    @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) OffsetDateTime fim,
                                    Authentication auth) {
        checkResource(resource, auth);
        if (page < 0 || page > 1000000 || size < 1 || size > 100) throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        if (resource.equals("acessos")) return listExternalAccesses(TenantContext.getCurrentTenant(), page, size);
        String query = QUERIES.get(resource);
        Long tenant = TenantContext.getCurrentTenant();
        if (resource.equals("auditoria")) {
            if ((usuarioId != null && usuarioId < 1) || (acao != null && acao.length() > 50)
                || (inicio != null && fim != null && !inicio.isBefore(fim))) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Filtros de auditoria inválidos.");
            }
            return history.list(tenant, new HistoricoAtividadesService.Filter(usuarioId, acao, inicio, fim), page, size);
        }
        var rows = em.createQuery("select e " + query + " order by e.id desc")
            .setParameter("tenant", tenant).setFirstResult(page * size).setMaxResults(size).getResultList();
        Long total = em.createQuery("select count(e) " + query, Long.class).setParameter("tenant", tenant).getSingleResult();
        var fields=LIST_FIELDS.get(resource);
        if(fields==null)throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR,"Projeção da listagem não configurada.");
        List<Map<String,Object>> items=rows.stream().map(row->{
            var bean=new BeanWrapperImpl(row);var projected=new LinkedHashMap<String,Object>();projected.put("id",bean.getPropertyValue("id"));
            for(String field:fields)projected.put(field,bean.getPropertyValue(field));
            return projected;
        }).toList();
        return Map.of("items", items, "total", total, "page", page, "size", size);
    }

    private Map<String,Object> listExternalAccesses(Long tenant, int page, int size) {
        var rows = em.createQuery("""
            select a.id, a.usuarioId, u.nome, a.perfil, a.projetoObraId, p.nome,
                   a.unidadeImobiliariaId, unit.codigoUnidade, a.fornecedorB2bId, supplier.razaoSocial
            from AcessoExternoEntity a
            left join UsuarioEntity u on u.id=a.usuarioId and u.empresaId=a.empresaId
            left join ProjetoObraEntity p on p.id=a.projetoObraId and p.empresaId=a.empresaId
            left join UnidadeImobiliariaEntity unit on unit.id=a.unidadeImobiliariaId and unit.projetoObraId=a.projetoObraId
            left join FornecedorB2BEntity supplier on supplier.id=a.fornecedorB2bId and supplier.empresaId=a.empresaId
            where a.empresaId=:tenant order by a.id desc
            """, Object[].class).setParameter("tenant", tenant)
            .setFirstResult(page * size).setMaxResults(size).getResultList();
        var items = rows.stream().map(row -> {
            var item = new LinkedHashMap<String,Object>();
            item.put("id", row[0]); item.put("usuarioId", row[1]); item.put("usuarioNome", row[2]); item.put("perfil", row[3]);
            item.put("projetoObraId", row[4]); item.put("projetoNome", row[5]);
            item.put("unidadeImobiliariaId", row[6]); item.put("unidadeCodigo", row[7]);
            item.put("fornecedorB2bId", row[8]); item.put("fornecedorNome", row[9]);
            return item;
        }).toList();
        Long total = em.createQuery("select count(a) from AcessoExternoEntity a where a.empresaId=:tenant", Long.class)
            .setParameter("tenant", tenant).getSingleResult();
        return Map.of("items", items, "total", total, "page", page, "size", size);
    }

    @PostMapping("/projetos")
    @ResponseStatus(HttpStatus.CREATED)
    @Transactional
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','GERENTE_OBRA','INCORPORADOR')")
    public ProjetoObraEntity createProject(@Valid @RequestBody ProjectRequest request, Authentication auth) {
        licenca.project(TenantContext.getCurrentTenant());
        dates.newPeriod(request.dataInicio(),request.dataPrevisaoFim());
        var engineer = em.find(UsuarioEntity.class, request.engenheiroResponsavelId());
        if (engineer == null || !Objects.equals(engineer.getEmpresaId(), TenantContext.getCurrentTenant()) ||
            !Boolean.TRUE.equals(engineer.getAtivo()) || !Set.of("ENGENHEIRO", "GERENTE_OBRA").contains(engineer.getPerfil())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Informe um engenheiro ativo da sua empresa.");
        }
        var project = ProjetoObraEntity.builder().empresaId(TenantContext.getCurrentTenant())
            .engenheiroResponsavelId(engineer.getId()).nome(request.nome().trim()).vgvEstimado(request.vgvEstimado())
            .areaTotalM2(request.areaTotalM2()).dataInicio(request.dataInicio()).dataPrevisaoFim(request.dataPrevisaoFim()).build();
        em.persist(project);
        em.persist(LogAuditoriaEntity.builder().empresaId(TenantContext.getCurrentTenant()).usuarioId(Long.valueOf(auth.getName()))
            .acao("CRIAR_PROJETO").entidadeAfetada("projeto_obra").entidadeId(project.getId()).build());
        notifications.notifyProject(project.getId(),Long.valueOf(auth.getName()),"projeto:"+project.getId()+":criado","Novo projeto criado: "+project.getNome()+".",Set.of("SUPER_ADMIN","GERENTE_OBRA","ENGENHEIRO","ARQUITETO","MESTRE_OBRA","ALMOXARIFE","INCORPORADOR"));
        return project;
    }

    @GetMapping("/engenheiros")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','GERENTE_OBRA','INCORPORADOR')")
    public List<Map<String, Object>> engineers() {
        return em.createQuery("select u from UsuarioEntity u where u.empresaId = :tenant and u.ativo = true and u.perfil in ('ENGENHEIRO','GERENTE_OBRA') order by u.nome", UsuarioEntity.class)
            .setParameter("tenant", TenantContext.getCurrentTenant()).getResultList().stream()
            .map(u -> Map.<String, Object>of("id", u.getId(), "nome", u.getNome())).toList();
    }

    @PutMapping("/projetos/{id}") @Transactional
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','GERENTE_OBRA','INCORPORADOR')")
    public ProjetoObraEntity updateProject(@PathVariable Long id,@Valid @RequestBody ProjectRequest r,Authentication a) {
        var p=em.find(ProjetoObraEntity.class,id,jakarta.persistence.LockModeType.PESSIMISTIC_WRITE);
        if(p==null || !TenantContext.getCurrentTenant().equals(p.getEmpresaId())) throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        dates.changedPeriod(r.dataInicio(),r.dataPrevisaoFim(),p.getDataInicio(),p.getDataPrevisaoFim());
        var engineer=em.find(UsuarioEntity.class,r.engenheiroResponsavelId());
        if(engineer==null || !p.getEmpresaId().equals(engineer.getEmpresaId()) || !Boolean.TRUE.equals(engineer.getAtivo()) || !Set.of("ENGENHEIRO","GERENTE_OBRA").contains(engineer.getPerfil()) || r.dataPrevisaoFim().isBefore(r.dataInicio())) throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        Long oldEngineer=p.getEngenheiroResponsavelId();p.setNome(r.nome().trim());p.setEngenheiroResponsavelId(r.engenheiroResponsavelId());p.setVgvEstimado(r.vgvEstimado());p.setAreaTotalM2(r.areaTotalM2());p.setDataInicio(r.dataInicio());p.setDataPrevisaoFim(r.dataPrevisaoFim());
        em.persist(LogAuditoriaEntity.builder().empresaId(p.getEmpresaId()).usuarioId(Long.valueOf(a.getName())).acao("ATUALIZAR_PROJETO").entidadeAfetada("projeto_obra").entidadeId(id).build());
        if(!Objects.equals(oldEngineer,p.getEngenheiroResponsavelId())){
            String event="projeto:"+id+":responsavel:"+oldEngineer+":"+p.getEngenheiroResponsavelId();
            notifications.sendOnce(oldEngineer,event+":anterior","Sua responsabilidade pelo projeto "+p.getNome()+" foi encerrada.");
            notifications.notifyProject(id,Long.valueOf(a.getName()),event+":novo","Você foi definido como engenheiro responsável pelo projeto "+p.getNome()+".",Set.of("SUPER_ADMIN","GERENTE_OBRA","ENGENHEIRO"));
        }
        return p;
    }

    public record ProjectRequest(@NotBlank @Size(max = 150) String nome, @NotNull @Positive Long engenheiroResponsavelId,
        @NotNull @DecimalMin("0") @Digits(integer = 13, fraction = 2) BigDecimal vgvEstimado,
        @NotNull @DecimalMin(value = "0", inclusive = false) @Digits(integer = 10, fraction = 2) BigDecimal areaTotalM2,
        @NotNull LocalDate dataInicio, @NotNull LocalDate dataPrevisaoFim) {}
}
