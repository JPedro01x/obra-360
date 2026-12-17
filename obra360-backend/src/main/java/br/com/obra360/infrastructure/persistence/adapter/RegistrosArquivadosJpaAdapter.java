package br.com.obra360.infrastructure.persistence.adapter;

import br.com.obra360.application.model.PaginaRegistrosArquivados;
import br.com.obra360.application.model.RegistroArquivado;
import br.com.obra360.application.port.out.RegistrosArquivadosPort;
import jakarta.persistence.EntityManager;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import java.util.List;
import java.util.Map;

@Repository
public class RegistrosArquivadosJpaAdapter implements RegistrosArquivadosPort {
    private record QueryDefinition(String entity, String label, String scope) {}
    private static final String TENANT = "e.empresaId = :tenant";
    private static final Map<String, QueryDefinition> QUERIES = Map.of(
        "documentos", new QueryDefinition("DocumentoProjetoEntity", "titulo", "e.projetoObraId in (select p.id from ProjetoObraEntity p where p.empresaId = :tenant)"),
        "equipes", new QueryDefinition("EquipeTrabalhoEntity", "nomeEquipe", "e.projetoObraId in (select p.id from ProjetoObraEntity p where p.empresaId = :tenant)"),
        "materiais", new QueryDefinition("ItemEstoqueEntity", "nome", TENANT),
        "fornecedores", new QueryDefinition("FornecedorB2BEntity", "razaoSocial", TENANT),
        "modelos", new QueryDefinition("ModeloObraEntity", "nome", TENANT),
        "candidatos", new QueryDefinition("RhCandidatoEntity", "nome", TENANT),
        "lancamentos", new QueryDefinition("RhLancamentoEntity", "descricao", TENANT)
    );

    private final EntityManager entityManager;
    public RegistrosArquivadosJpaAdapter(EntityManager entityManager) { this.entityManager = entityManager; }

    @Override @Transactional(readOnly = true)
    public PaginaRegistrosArquivados listar(long empresaId, String categoria, int page, int size) {
        var definition = QUERIES.get(categoria);
        if (definition == null) throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        var query = "select e.id, e." + definition.label() + " from " + definition.entity() + " e where e.arquivado = true and " + definition.scope() + " order by e.id desc";
        var rows = entityManager.createQuery(query, Object[].class).setParameter("tenant", empresaId)
            .setFirstResult(page * size).setMaxResults(size + 1).getResultList();
        var items = rows.stream().limit(size).map(row -> new RegistroArquivado((Long) row[0], (String) row[1])).toList();
        return new PaginaRegistrosArquivados(items, rows.size() > size);
    }
}
