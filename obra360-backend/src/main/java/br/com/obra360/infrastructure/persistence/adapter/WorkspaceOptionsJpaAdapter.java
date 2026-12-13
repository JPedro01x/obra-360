package br.com.obra360.infrastructure.persistence.adapter;

import br.com.obra360.application.port.out.WorkspaceOptionsPort;
import br.com.obra360.domain.entity.ContratoServicoEntity;
import br.com.obra360.domain.entity.ProjetoObraEntity;
import br.com.obra360.domain.entity.SolicitacaoServicoEntity;
import jakarta.persistence.EntityManager;
import jakarta.persistence.TypedQuery;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

@Repository
@RequiredArgsConstructor
public class WorkspaceOptionsJpaAdapter implements WorkspaceOptionsPort {
    private static final String PROJECT_SCOPE = "e.projetoObraId in (select p.id from ProjetoObraEntity p where p.empresaId=:tenant)";
    private static final Set<String> PROJECT_LINKED = Set.of("equipes", "estoque", "contratos", "unidades", "ordens");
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
            "ordens", new String[]{"SolicitacaoServicoEntity", "codigoProtocolo", "e.contratoServicoId in (select c.id from ContratoServicoEntity c where c.empresaId=:tenant) and e.statusOs in ('ABERTO','EM_ANDAMENTO')"});

    private final EntityManager em;

    @Override
    @Transactional(readOnly = true)
    public List<Map<String, Object>> buscar(long empresaId, String recurso, String busca,
            Long projetoObraId, Long contratoServicoId, Long ordemServicoId) {
        String[] definition = DEFINITIONS.get(recurso);
        if (definition == null) throw new ResponseStatusException(HttpStatus.BAD_REQUEST);

        Long projectFilter = projetoObraId;
        if (contratoServicoId != null) {
            Long contractProject = em.createQuery("select c.projetoObraId from ContratoServicoEntity c where c.id=:id and c.empresaId=:tenant", Long.class)
                    .setParameter("id", contratoServicoId).setParameter("tenant", empresaId).getResultStream().findFirst()
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
            if (projectFilter != null && !projectFilter.equals(contractProject)) throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
            projectFilter = contractProject;
        }
        if (ordemServicoId != null) {
            Long contractProject = em.createQuery("select c.projetoObraId from SolicitacaoServicoEntity e, ContratoServicoEntity c where e.id=:id and c.id=e.contratoServicoId and c.empresaId=:tenant", Long.class)
                    .setParameter("id", ordemServicoId).setParameter("tenant", empresaId).getResultStream().findFirst()
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
            if (projectFilter != null && !projectFilter.equals(contractProject)) throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
            projectFilter = contractProject;
        }
        boolean projectLinked = PROJECT_LINKED.contains(recurso);
        if (projectFilter != null) {
            if (!projectLinked) throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
            boolean exists = !em.createQuery("select p.id from ProjetoObraEntity p where p.id=:id and p.empresaId=:tenant", Long.class)
                    .setParameter("id", projectFilter).setParameter("tenant", empresaId).getResultList().isEmpty();
            if (!exists) throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }

        String joins = projectLinked ? (recurso.equals("ordens")
                ? " join ContratoServicoEntity c on c.id=e.contratoServicoId join ProjetoObraEntity p on p.id=c.projetoObraId"
                : " join ProjetoObraEntity p on p.id=e.projetoObraId") : "";
        String columns = projectLinked ? ",p.id,p.nome" : "";
        String extra = projectLinked ? " and p.empresaId=:tenant" : "";
        if (projectFilter != null) extra += " and p.id=:project";
        String jpql = "select e.id,e." + definition[1] + columns + " from " + definition[0] + " e" + joins
                + " where " + definition[2] + extra + " and lower(e." + definition[1] + ") like :q order by e." + definition[1];
        TypedQuery<Object[]> query = em.createQuery(jpql, Object[].class)
                .setParameter("tenant", empresaId)
                .setParameter("q", "%" + busca.toLowerCase(Locale.ROOT) + "%")
                .setMaxResults(100);
        if (projectFilter != null) query.setParameter("project", projectFilter);
        return query.getResultList().stream().map(row -> {
            var option = new LinkedHashMap<String, Object>();
            option.put("id", row[0]);
            option.put("nome", row[1]);
            if (projectLinked) {
                option.put("projetoObraId", row[2]);
                option.put("empreendimento", row[3]);
            }
            return (Map<String, Object>) option;
        }).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<Map<String, Object>> propostas(long empresaId, long requisicaoCompraId, String busca) {
        var rows = em.createQuery("select c.id,f.razaoSocial,c.valorProposta,c.prazoEntregaDias from CotacaoB2BEntity c, FornecedorB2BEntity f "
                        + "where c.fornecedorB2bId=f.id and f.empresaId=c.empresaId and c.empresaId=:tenant and c.requisicaoCompraId=:id "
                        + "and lower(f.razaoSocial) like :q order by c.valorProposta", Object[].class)
                .setParameter("tenant", empresaId)
                .setParameter("id", requisicaoCompraId)
                .setParameter("q", "%" + busca.toLowerCase(Locale.ROOT) + "%")
                .setMaxResults(100).getResultList();
        return rows.stream().map(row -> Map.<String, Object>of("id", row[0],
                "nome", row[1] + " — R$ " + row[2] + " — " + row[3] + " dias")).toList();
    }
}
