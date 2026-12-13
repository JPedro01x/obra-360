package br.com.obra360.infrastructure.persistence.adapter;

import br.com.obra360.application.exception.ArquivadosException;
import br.com.obra360.application.port.out.ArquivadosPort;
import br.com.obra360.application.port.out.DocumentStoragePort;
import br.com.obra360.application.service.OperacaoService;
import br.com.obra360.domain.entity.*;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import lombok.RequiredArgsConstructor;
import org.hibernate.Session;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import java.io.IOException;
import java.util.List;
import java.util.Map;

@Repository
@RequiredArgsConstructor
public class ArquivadosJpaAdapter implements ArquivadosPort {
    private record Category(String entity, String label, String scope) { }
    private static final String TENANT = "e.empresaId = :tenant";
    private static final String PROJECT_TENANT = "e.projetoObraId in (select p.id from ProjetoObraEntity p where p.empresaId = :tenant)";
    private static final Map<String, Category> CATEGORIES = Map.of(
            "documentos", new Category("DocumentoProjetoEntity", "titulo", PROJECT_TENANT),
            "projetos", new Category("ProjetoObraEntity", "nome", TENANT),
            "equipes", new Category("EquipeTrabalhoEntity", "nomeEquipe", PROJECT_TENANT),
            "materiais", new Category("ItemEstoqueEntity", "nome", TENANT),
            "fornecedores", new Category("FornecedorB2BEntity", "razaoSocial", TENANT),
            "modelos", new Category("ModeloObraEntity", "nome", TENANT),
            "candidatos", new Category("RhCandidatoEntity", "nome", TENANT),
            "lancamentos", new Category("RhLancamentoEntity", "descricao", TENANT));

    private final EntityManager em;
    private final OperacaoService operations;
    private final DocumentStoragePort storage;

    @Override @Transactional
    public Page listar(long empresaId, String categoria, int pagina) {
        var definition = category(categoria);
        var from = " from " + definition.entity() + " e where e.arquivado = true and " + definition.scope();
        var rows = em.createQuery("select e.id, e." + definition.label() + from + " order by e.id desc", Object[].class)
                .setParameter("tenant", empresaId).setFirstResult(pagina * 25).setMaxResults(26).getResultList();
        return new Page(rows.stream().limit(25).map(row -> new Item((Long) row[0], (String) row[1])).toList(), rows.size() > 25);
    }

    @Override @Transactional
    public void restaurar(long empresaId, long usuarioId, String categoria, long id) {
        var definition = category(categoria);
        var entry = findArchived(definition, empresaId, id);
        if (entry instanceof RhLancamentoEntity line) restorePayrollLine(line, empresaId);
        else {
            em.createQuery("update " + definition.entity() + " e set e.arquivado=false where e.id=:id")
                    .setParameter("id", id).executeUpdate();
            em.refresh(entry);
        }
        operations.audit("RESTAURAR_ARQUIVADO", categoria, id, usuarioId);
    }

    @Override @Transactional
    public void excluirDefinitivamente(long empresaId, long usuarioId, String categoria, long id, String nomeConfirmado) {
        var definition = category(categoria);
        var entry = findArchived(definition, empresaId, id);
        var name = em.createQuery("select e." + definition.label() + " from " + definition.entity() + " e where e.id=:id", String.class)
                .setParameter("id", id).getSingleResult();
        if (!name.equals(nomeConfirmado)) throw conflict("O nome de confirmação não corresponde ao registro.");
        verifyNoLinks(categoria, id, entry);
        operations.audit("EXCLUIR_ARQUIVADO", categoria, id, usuarioId);
        em.remove(entry); em.flush();
        if (entry instanceof DocumentoProjetoEntity document && document.getUrlArmazenamento().matches("[0-9a-fA-F-]{36}")) {
            String reference = document.getUrlArmazenamento();
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override public void afterCommit() { try { storage.delete(reference); } catch (IOException ignored) { } }
            });
        }
    }

    private Category category(String name) {
        var definition = CATEGORIES.get(name);
        if (definition == null) throw missing("Categoria não encontrada.");
        return definition;
    }
    private Object findArchived(Category definition, long empresaId, Long id) {
        return em.createQuery("select e from " + definition.entity() + " e where e.id=:id and e.arquivado=true and " + definition.scope(), Object.class)
                .setParameter("id", id).setParameter("tenant", empresaId).setLockMode(LockModeType.PESSIMISTIC_WRITE)
                .getResultList().stream().findFirst().orElseThrow(() -> missing("Registro arquivado não encontrado nesta empresa."));
    }
    private void restorePayrollLine(RhLancamentoEntity line, long empresaId) {
        var payroll = em.find(RhFolhaEntity.class, line.getFolhaId(), LockModeType.PESSIMISTIC_WRITE);
        if (payroll == null || !payroll.getEmpresaId().equals(empresaId) || !"ABERTA".equals(payroll.getSituacao()))
            throw conflict("Só é possível restaurar lançamentos de uma folha aberta.");
        line.setArquivado(false);
        if ("PROVENTO".equals(line.getNatureza())) payroll.setTotalProventos(payroll.getTotalProventos().add(line.getValor()));
        else payroll.setTotalDescontos(payroll.getTotalDescontos().add(line.getValor()));
    }
    private void verifyNoLinks(String category, Long id, Object entry) {
        if (entry instanceof ItemEstoqueEntity item && item.getQuantidadeAtual().signum() != 0)
            throw conflict("Este material ainda possui saldo.");
        if (entry instanceof DocumentoProjetoEntity document && !document.getUrlArmazenamento().matches("[0-9a-fA-F-]{36}"))
            throw conflict("A localização do arquivo exige revisão antes da exclusão.");
        var columns = switch (category) {
            case "projetos" -> List.of("projeto_obra_id");
            case "equipes" -> List.of("equipe_trabalho_id", "equipe_id");
            case "fornecedores" -> List.of("fornecedor_b2b_id", "fornecedor_id");
            case "materiais" -> List.of("item_estoque_id");
            case "modelos" -> List.of("modelo_id", "modelo_obra_id");
            case "documentos" -> List.of("documento_projeto_id", "documento_anterior_id");
            case "candidatos" -> List.of("candidato_id");
            case "lancamentos" -> List.of("lancamento_id");
            default -> throw missing("Categoria não encontrada.");
        };
        boolean linked = em.unwrap(Session.class).doReturningWork(connection -> {
            var metadata = connection.getMetaData();
            var quote = metadata.getIdentifierQuoteString().trim();
            for (var column : columns) {
                var lookup = metadata.storesUpperCaseIdentifiers() ? column.toUpperCase(java.util.Locale.ROOT) : column;
                try (var matches = metadata.getColumns(null, connection.getSchema(), null, lookup)) {
                    while (matches.next()) {
                        if (!lookup.equals(matches.getString("COLUMN_NAME"))) continue;
                        var table = matches.getString("TABLE_NAME");
                        if (!table.matches("[A-Za-z0-9_]+")) continue;
                        try (var statement = connection.prepareStatement("select 1 from " + quote + table + quote + " where " + quote + lookup + quote + " = ?")) {
                            statement.setLong(1, id); statement.setMaxRows(1);
                            try (var rows = statement.executeQuery()) { if (rows.next()) return true; }
                        }
                    }
                }
            }
            return false;
        });
        if (linked) throw conflict("Este registro possui vínculos ou histórico e deve permanecer arquivado.");
    }
    private ArquivadosException missing(String message) { return new ArquivadosException(ArquivadosException.Codigo.NAO_ENCONTRADO, message); }
    private ArquivadosException conflict(String message) { return new ArquivadosException(ArquivadosException.Codigo.CONFLITO, message); }
}
