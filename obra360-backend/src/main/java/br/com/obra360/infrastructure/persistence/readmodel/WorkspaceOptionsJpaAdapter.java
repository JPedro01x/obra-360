package br.com.obra360.infrastructure.persistence.readmodel;

import br.com.obra360.application.model.WorkspaceOptionsQuery;
import br.com.obra360.application.model.WorkspaceOption;
import br.com.obra360.application.port.out.WorkspaceOptionsReadPort;
import br.com.obra360.domain.entity.ContratoServicoEntity;
import br.com.obra360.domain.entity.ProjetoObraEntity;
import br.com.obra360.domain.entity.SolicitacaoServicoEntity;
import jakarta.persistence.EntityManager;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import java.util.List;
import java.util.Map;

@Repository
public class WorkspaceOptionsJpaAdapter implements WorkspaceOptionsReadPort {
    private static final String PROJECT_SCOPE = "e.projetoObraId in (select p.id from ProjetoObraEntity p where p.empresaId=:tenant)";
    private static final Map<String, String[]> DEFINITIONS = Map.of(
        "projetos", new String[]{"ProjetoObraEntity", "nome", "e.arquivado=false and e.empresaId=:tenant"},
        "equipes", new String[]{"EquipeTrabalhoEntity", "nomeEquipe", "e.arquivado=false and " + PROJECT_SCOPE},
        "estoque", new String[]{"ItemEstoqueEntity", "nome", "e.arquivado=false and e.empresaId=:tenant"},
        "contratos", new String[]{"ContratoServicoEntity", "numeroContrato", "e.empresaId=:tenant"},
        "fornecedores", new String[]{"FornecedorB2BEntity", "razaoSocial", "e.arquivado=false and e.empresaId=:tenant"},
        "usuarios", new String[]{"UsuarioEntity", "nome", "e.empresaId=:tenant and e.ativo=true"},
        "lideres", new String[]{"UsuarioEntity", "nome", "e.empresaId=:tenant and e.ativo=true and e.perfil in ('SUPER_ADMIN','GERENTE_OBRA','ENGENHEIRO','MESTRE_OBRA')"},
        "engenheiros", new String[]{"UsuarioEntity", "nome", "e.empresaId=:tenant and e.ativo=true and e.perfil in ('ENGENHEIRO','GERENTE_OBRA')"},
        "unidades", new String[]{"UnidadeImobiliariaEntity", "codigoUnidade", PROJECT_SCOPE},
        "ordens", new String[]{"SolicitacaoServicoEntity", "codigoProtocolo", "e.contratoServicoId in (select c.id from ContratoServicoEntity c where c.empresaId=:tenant) and e.statusOs in ('ABERTO','EM_ANDAMENTO')"}
    );

    private final EntityManager entityManager;

    public WorkspaceOptionsJpaAdapter(EntityManager entityManager) {
        this.entityManager = entityManager;
    }

    @Override
    @Transactional(readOnly = true)
    public List<WorkspaceOption> listar(long empresaId, WorkspaceOptionsQuery consulta) {
        String recurso = consulta.recurso();
        String termo = consulta.termo();
        if (recurso.matches("propostas-[0-9]{1,18}")) return propostas(empresaId, recurso, termo);
        String[] definition = DEFINITIONS.get(recurso);
        if (definition == null) throw new ResponseStatusException(HttpStatus.BAD_REQUEST);

        Long projectFilter = consulta.projetoObraId();
        if (consulta.contratoServicoId() != null) {
            if (!recurso.equals("equipes") || consulta.contratoServicoId() < 1)
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
            ContratoServicoEntity contract = entityManager.find(ContratoServicoEntity.class, consulta.contratoServicoId());
            if (contract == null || !Long.valueOf(empresaId).equals(contract.getEmpresaId()))
                throw new ResponseStatusException(HttpStatus.NOT_FOUND);
            if (projectFilter != null && !projectFilter.equals(contract.getProjetoObraId()))
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
            projectFilter = contract.getProjetoObraId();
        }
        if (consulta.ordemServicoId() != null) {
            if (!recurso.equals("estoque") || consulta.ordemServicoId() < 1)
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
            SolicitacaoServicoEntity order = entityManager.find(SolicitacaoServicoEntity.class, consulta.ordemServicoId());
            ContratoServicoEntity contract = order == null ? null : entityManager.find(ContratoServicoEntity.class, order.getContratoServicoId());
            if (contract == null || !Long.valueOf(empresaId).equals(contract.getEmpresaId()))
                throw new ResponseStatusException(HttpStatus.NOT_FOUND);
            if (projectFilter != null && !projectFilter.equals(contract.getProjetoObraId()))
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
            projectFilter = contract.getProjetoObraId();
        }

        boolean projectLinked = List.of("equipes", "estoque", "contratos", "unidades", "ordens").contains(recurso);
        if (projectFilter != null) {
            if (!projectLinked || projectFilter < 1) throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
            ProjetoObraEntity project = entityManager.find(ProjetoObraEntity.class, projectFilter);
            if (project == null || !Long.valueOf(empresaId).equals(project.getEmpresaId()))
                throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }

        String joins = projectLinked
            ? (recurso.equals("ordens")
                ? " join ContratoServicoEntity c on c.id=e.contratoServicoId join ProjetoObraEntity p on p.id=c.projetoObraId"
                : " join ProjetoObraEntity p on p.id=e.projetoObraId")
            : "";
        String columns = projectLinked ? ",p.id,p.nome" : "";
        String extra = projectLinked ? " and p.empresaId=:tenant" : "";
        if (projectFilter != null) extra += " and p.id=:project";
        var query = entityManager.createQuery("select e.id,e." + definition[1] + columns + " from " + definition[0] + " e" + joins +
            " where " + definition[2] + extra + " and lower(e." + definition[1] + ") like :q order by e." + definition[1], Object[].class)
            .setParameter("tenant", empresaId).setParameter("q", "%" + termo.toLowerCase(java.util.Locale.ROOT) + "%").setMaxResults(100);
        if (projectFilter != null) query.setParameter("project", projectFilter);
        return query.getResultList().stream().map(row -> new WorkspaceOption(
            (Long) row[0], (String) row[1], projectLinked ? (Long) row[2] : null,
            projectLinked ? (String) row[3] : null)).toList();
    }

    private List<WorkspaceOption> propostas(long empresaId, String recurso, String termo) {
        Long requisicaoId = Long.valueOf(recurso.substring("propostas-".length()));
        var rows = entityManager.createQuery("select c.id,f.razaoSocial,c.valorProposta,c.prazoEntregaDias from CotacaoB2BEntity c, " +
            "FornecedorB2BEntity f where c.fornecedorB2bId=f.id and c.empresaId=:tenant and c.requisicaoCompraId=:id " +
            "and lower(f.razaoSocial) like :q order by c.valorProposta", Object[].class)
            .setParameter("tenant", empresaId).setParameter("id", requisicaoId)
            .setParameter("q", "%" + termo.toLowerCase(java.util.Locale.ROOT) + "%").setMaxResults(100).getResultList();
        return rows.stream().map(row -> new WorkspaceOption((Long) row[0],
            row[1] + " — R$ " + row[2] + " — " + row[3] + " dias", null, null)).toList();
    }
}
