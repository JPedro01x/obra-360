package br.com.obra360.infrastructure.web.controller;

import br.com.obra360.infrastructure.security.TenantContext;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import br.com.obra360.application.port.out.ArquivoPrivadoPort;
import br.com.obra360.application.service.OperacaoService;
import br.com.obra360.application.usecase.RestaurarProjeto;
import br.com.obra360.application.usecase.ListarProjetosArquivados;
import br.com.obra360.application.usecase.ListarRegistrosArquivados;
import br.com.obra360.domain.entity.*;
import java.io.IOException;
import org.hibernate.Session;
import org.springframework.security.core.Authentication;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/v1/workspace/arquivados")
public class ArquivadosController {
    private record Category(String entity, String label, String scope) {}
    private static final String TENANT = "e.empresaId = :tenant";
    private static final String PROJECT_TENANT =
        "e.projetoObraId in (select p.id from ProjetoObraEntity p where p.empresaId = :tenant)";
    private static final Map<String, Category> CATEGORIES = Map.of(
        "documentos", new Category("DocumentoProjetoEntity", "titulo", PROJECT_TENANT),
        "projetos", new Category("ProjetoObraEntity", "nome", TENANT),
        "equipes", new Category("EquipeTrabalhoEntity", "nomeEquipe",
            "e.projetoObraId in (select p.id from ProjetoObraEntity p where p.empresaId = :tenant)"),
        "materiais", new Category("ItemEstoqueEntity", "nome", TENANT),
        "fornecedores", new Category("FornecedorB2BEntity", "razaoSocial", TENANT),
        "modelos", new Category("ModeloObraEntity", "nome", TENANT),
        "candidatos", new Category("RhCandidatoEntity", "nome", TENANT),
        "lancamentos", new Category("RhLancamentoEntity", "descricao", TENANT)
    );

    private final EntityManager em;

    private final OperacaoService operations;
    private final ArquivoPrivadoPort storage;
    private final RestaurarProjeto restaurarProjeto;
    private final ListarProjetosArquivados listarProjetosArquivados;
    private final ListarRegistrosArquivados listarRegistrosArquivados;

    public ArquivadosController(EntityManager em, OperacaoService operations, ArquivoPrivadoPort storage,
                                RestaurarProjeto restaurarProjeto, ListarProjetosArquivados listarProjetosArquivados,
                                ListarRegistrosArquivados listarRegistrosArquivados) {
        this.em = em;
        this.operations = operations;
        this.storage = storage;
        this.restaurarProjeto = restaurarProjeto;
        this.listarProjetosArquivados = listarProjetosArquivados;
        this.listarRegistrosArquivados = listarRegistrosArquivados;
    }

    @GetMapping("/{category}")
    @PreAuthorize("hasRole('SUPER_ADMIN') or (hasRole('RH') and (#category == 'candidatos' or #category == 'lancamentos'))")
    public ArchivePage list(@PathVariable String category, @RequestParam(defaultValue = "0") int page) {
        var definition = CATEGORIES.get(category);
        if (definition == null) throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        if (page < 0 || page > Integer.MAX_VALUE / 25)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        if ("projetos".equals(category)) {
            var rows = listarProjetosArquivados.executar(TenantContext.getCurrentTenant(), page);
            return new ArchivePage(rows.stream().limit(25)
                .map(project -> new ArchiveItem(project.id(), project.nome())).toList(), rows.size() > 25);
        }
        var tenant = TenantContext.getCurrentTenant();
        if (tenant == null) throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        try {
            var result = listarRegistrosArquivados.executar(tenant, category, page);
            return new ArchivePage(result.items().stream().map(row -> new ArchiveItem(row.id(), row.nome())).toList(), result.hasNext());
        } catch (IllegalArgumentException invalid) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, invalid.getMessage());
        }
    }

    @PostMapping("/{category}/{id}/restaurar")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasRole('SUPER_ADMIN') or (hasRole('RH') and (#category == 'candidatos' or #category == 'lancamentos'))")
    @Transactional
    public void restore(@PathVariable String category, @PathVariable Long id, Authentication auth) {
        var definition = category(category);
        if ("projetos".equals(category)) {
            restaurarProjeto.executar(TenantContext.getCurrentTenant(), id, Long.valueOf(auth.getName()));
            return;
        }
        var entry = findArchived(definition, id);
        if (entry instanceof RhLancamentoEntity line) restorePayrollLine(line);
        else {
            em.createQuery("update " + definition.entity() + " e set e.arquivado=false where e.id=:id")
                .setParameter("id", id).executeUpdate();
            em.refresh(entry);
        }
        operations.audit("RESTAURAR_ARQUIVADO", category, id, Long.valueOf(auth.getName()));
    }

    @DeleteMapping("/{category}/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    @Transactional(rollbackFor = IOException.class)
    public void purge(@PathVariable String category, @PathVariable Long id,
                      @RequestBody Confirmation confirmation, Authentication auth) throws IOException {
        var definition = category(category);
        var entry = findArchived(definition, id);
        var name = em.createQuery("select e." + definition.label() + " from " + definition.entity()
                + " e where e.id=:id", String.class).setParameter("id", id).getSingleResult();
        if (!name.equals(confirmation.nome()))
            throw new ResponseStatusException(HttpStatus.CONFLICT, "O nome de confirmação não corresponde ao registro.");
        verifyNoLinks(category, id, entry);
        operations.audit("EXCLUIR_ARQUIVADO", category, id, Long.valueOf(auth.getName()));
        em.remove(entry);
        em.flush();
        if (entry instanceof DocumentoProjetoEntity document
            && document.getUrlArmazenamento().matches("[0-9a-fA-F-]{36}")) {
            storage.delete(document.getUrlArmazenamento());
        }
    }

    private Category category(String name) {
        var definition = CATEGORIES.get(name);
        if (definition == null) throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        return definition;
    }

    private Object findArchived(Category definition, Long id) {
        return em.createQuery("select e from " + definition.entity()
                + " e where e.id=:id and e.arquivado=true and " + definition.scope(), Object.class)
            .setParameter("id", id).setParameter("tenant", TenantContext.getCurrentTenant())
            .setLockMode(LockModeType.PESSIMISTIC_WRITE)
            .getResultList().stream().findFirst()
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }

    private void restorePayrollLine(RhLancamentoEntity line) {
        var payroll = em.find(RhFolhaEntity.class, line.getFolhaId(), LockModeType.PESSIMISTIC_WRITE);
        if (payroll == null || !payroll.getEmpresaId().equals(TenantContext.getCurrentTenant())
            || !"ABERTA".equals(payroll.getSituacao())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Só é possível restaurar lançamentos de uma folha aberta.");
        }
        line.setArquivado(false);
        if ("PROVENTO".equals(line.getNatureza()))
            payroll.setTotalProventos(payroll.getTotalProventos().add(line.getValor()));
        else payroll.setTotalDescontos(payroll.getTotalDescontos().add(line.getValor()));
    }

    private void verifyNoLinks(String category, Long id, Object entry) {
        if (entry instanceof ItemEstoqueEntity item && item.getQuantidadeAtual().signum() != 0)
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Este material ainda possui saldo.");
        if (entry instanceof DocumentoProjetoEntity document
            && !document.getUrlArmazenamento().matches("[0-9a-fA-F-]{36}"))
            throw new ResponseStatusException(HttpStatus.CONFLICT, "A localização do arquivo exige revisão antes da exclusão.");
        var columns = switch (category) {
            case "projetos" -> List.of("projeto_obra_id");
            case "equipes" -> List.of("equipe_trabalho_id", "equipe_id");
            case "fornecedores" -> List.of("fornecedor_b2b_id", "fornecedor_id");
            case "materiais" -> List.of("item_estoque_id");
            case "modelos" -> List.of("modelo_id", "modelo_obra_id");
            case "documentos" -> List.of("documento_projeto_id", "documento_anterior_id");
            case "candidatos" -> List.of("candidato_id");
            case "lancamentos" -> List.of("lancamento_id");
            default -> throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        };
        // Some older records reference IDs without a database foreign key.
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
                        try (var statement = connection.prepareStatement(
                            "select 1 from " + quote + table + quote + " where " + quote + lookup + quote + " = ?")) {
                            statement.setLong(1, id);
                            statement.setMaxRows(1);
                            try (var rows = statement.executeQuery()) {
                                if (rows.next()) return true;
                            }
                        }
                    }
                }
            }
            return false;
        });
        if (linked) throw new ResponseStatusException(HttpStatus.CONFLICT,
            "Este registro possui vínculos ou histórico e deve permanecer arquivado.");
    }

    public record Confirmation(String nome) {}
    public record ArchiveItem(Long id, String nome) {}
    public record ArchivePage(List<ArchiveItem> items, boolean hasNext) {}
}
