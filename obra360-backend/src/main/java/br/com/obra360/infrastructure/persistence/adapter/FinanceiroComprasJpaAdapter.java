package br.com.obra360.infrastructure.persistence.adapter;

import br.com.obra360.application.port.out.FinanceiroComprasPort;
import br.com.obra360.application.service.OperacaoService;
import br.com.obra360.domain.entity.TituloFinanceiroEntity;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import java.math.BigDecimal;
import java.time.LocalDate;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
@RequiredArgsConstructor
public class FinanceiroComprasJpaAdapter implements FinanceiroComprasPort {
    private final EntityManager em;
    private final OperacaoService operations;

    @Override
    @Transactional
    public void registrarContaPagar(Long empresaId, Long projetoId, String descricao, String fornecedor,
        BigDecimal valor, LocalDate vencimento, String origem, Long autorId) {
        if (empresaId == null || !empresaId.equals(br.com.obra360.infrastructure.security.TenantContext.getCurrentTenant()))
            throw new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.NOT_FOUND);
        operations.project(projetoId);
        if (valor == null || valor.signum() <= 0 || valor.scale() > 2 || vencimento == null
            || descricao == null || descricao.isBlank() || fornecedor == null || fornecedor.isBlank())
            throw new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.BAD_REQUEST,
                "Dados da conta a pagar inválidos.");
        var duplicate = em.createQuery("select count(t) from TituloFinanceiroEntity t where t.empresaId=:empresa and t.origem=:origem", Long.class)
            .setParameter("empresa", empresaId).setParameter("origem", origem).getSingleResult();
        if (duplicate > 0)
            throw new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.CONFLICT,
                "Já existe uma conta financeira para este pedido.");
        var title = new TituloFinanceiroEntity();
        title.setEmpresaId(empresaId);
        title.setProjetoObraId(projetoId);
        title.setTipo("PAGAR");
        title.setCategoria("MATERIAIS");
        title.setDescricao(descricao.trim());
        title.setContraparte(fornecedor.trim());
        title.setValor(valor);
        title.setBaixado(BigDecimal.ZERO);
        title.setVencimento(vencimento);
        title.setSituacao("ABERTO");
        title.setOrigem(origem);
        em.persist(title);
        operations.audit("CRIAR_TITULO_COMPRA", "titulo_financeiro", title.getId(), autorId);
    }

    @Override
    @Transactional
    public boolean cancelarContaPagar(Long empresaId, String origem, Long autorId) {
        var matches = em.createQuery("select t from TituloFinanceiroEntity t where t.empresaId=:empresa and t.origem=:origem",
                TituloFinanceiroEntity.class)
            .setParameter("empresa", empresaId).setParameter("origem", origem)
            .setLockMode(LockModeType.PESSIMISTIC_WRITE).getResultList();
        // Orders issued before this integration have no linked payable yet.
        if (matches.isEmpty()) return true;
        var title = matches.get(0);
        if ("CANCELADO".equals(title.getSituacao())) return true;
        if (title.getBaixado().signum() != 0 || !"ABERTO".equals(title.getSituacao())) return false;
        title.setSituacao("CANCELADO");
        operations.audit("CANCELAR_TITULO_COMPRA", "titulo_financeiro", title.getId(), autorId);
        return true;
    }
}
