package br.com.obra360.infrastructure.persistence.adapter;

import br.com.obra360.application.port.out.WorkspaceOverviewPort;
import jakarta.persistence.EntityManager;
import lombok.RequiredArgsConstructor;
import com.fasterxml.jackson.databind.ObjectMapper;
import br.com.obra360.domain.entity.EmpresaEntity;
import br.com.obra360.domain.entity.UsuarioEntity;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

@Repository
@RequiredArgsConstructor
public class WorkspaceOverviewJpaAdapter implements WorkspaceOverviewPort {
    private final EntityManager em;
    private final ObjectMapper mapper;

    @Override
    @Transactional(readOnly = true)
    public Summary resumo(long empresaId) {
        String orderScope = " from SolicitacaoServicoEntity e where e.contratoServicoId in "
                + "(select c.id from ContratoServicoEntity c where c.empresaId=:tenant)";
        long openOrders = em.createQuery("select count(e)" + orderScope
                        + " and e.statusOs in ('ABERTO','EM_ANDAMENTO')", Long.class)
                .setParameter("tenant", empresaId).getSingleResult();
        long lateOrders = em.createQuery("select count(e)" + orderScope
                        + " and e.statusOs in ('ABERTO','EM_ANDAMENTO') and e.dataLimiteSla<:now", Long.class)
                .setParameter("tenant", empresaId).setParameter("now", OffsetDateTime.now()).getSingleResult();
        long lowStock = em.createQuery("select count(e) from ItemEstoqueEntity e where e.arquivado=false "
                        + "and e.empresaId=:tenant and e.projetoObraId in "
                        + "(select p.id from ProjetoObraEntity p where p.empresaId=:tenant) "
                        + "and e.quantidadeAtual<e.estoqueMinimo", Long.class)
                .setParameter("tenant", empresaId).getSingleResult();
        var consumedCost = em.createQuery("select coalesce(sum(e.custoTotalInsumo),0) from ConsumoOrdemEntity e "
                        + "where e.itemEstoqueId in (select i.id from ItemEstoqueEntity i where i.empresaId=:tenant)",
                        java.math.BigDecimal.class)
                .setParameter("tenant", empresaId).getSingleResult();
        return new Summary(openOrders, lateOrders, lowStock, consumedCost);
    }

    @Override
    @Transactional(readOnly = true)
    public List<Engenheiro> engenheiros(long empresaId) {
        return em.createQuery("select u.id,u.nome from UsuarioEntity u where u.empresaId=:tenant and u.ativo=true "
                        + "and u.perfil in ('ENGENHEIRO','GERENTE_OBRA') order by u.nome", Object[].class)
                .setParameter("tenant", empresaId).getResultList().stream()
                .map(row -> new Engenheiro((Long) row[0], (String) row[1])).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public Map<String, Object> sessao(long usuarioId, long empresaId) {
        UsuarioEntity user = em.find(UsuarioEntity.class, usuarioId);
        EmpresaEntity company = em.find(EmpresaEntity.class, empresaId);
        if (company == null) throw new ResponseStatusException(HttpStatus.CONFLICT, "Empresa do usuário não encontrada.");
        if (user == null || !Objects.equals(user.getEmpresaId(), empresaId))
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Usuário não encontrado nesta empresa.");
        var result = new LinkedHashMap<String, Object>();
        result.put("id", user.getId());
        result.put("nome", user.getNome());
        result.put("email", user.getEmail());
        result.put("perfil", user.getPerfil());
        result.put("empresa", mapper.convertValue(company, Map.class));
        result.put("exigeTrocaSenha", user.isExigeTrocaSenha());
        result.put("googleVinculado", user.getGoogleSubject() != null);
        return result;
    }
}
