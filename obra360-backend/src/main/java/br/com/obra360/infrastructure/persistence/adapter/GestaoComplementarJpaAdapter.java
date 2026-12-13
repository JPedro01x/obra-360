package br.com.obra360.infrastructure.persistence.adapter;

import br.com.obra360.application.port.out.GestaoComplementarPort;
import br.com.obra360.application.exception.GestaoComplementarException;
import br.com.obra360.application.service.OperacaoService;
import br.com.obra360.domain.entity.CotacaoB2BEntity;
import br.com.obra360.domain.entity.FornecedorB2BEntity;
import br.com.obra360.domain.entity.UnidadeImobiliariaEntity;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
@RequiredArgsConstructor
public class GestaoComplementarJpaAdapter implements GestaoComplementarPort {
    private final EntityManager em;
    private final OperacaoService operations;

    @Override
    @Transactional
    public Unidade criarUnidade(Long empresaId, Long projetoObraId, String codigo, java.math.BigDecimal area,
                                java.math.BigDecimal valor, Long autorId) {
        operations.project(projetoObraId);
        var entity = UnidadeImobiliariaEntity.builder().projetoObraId(projetoObraId).codigoUnidade(codigo)
                .areaPrivativaM2(area).valorTabela(valor).statusVenda("DISPONIVEL").build();
        em.persist(entity);
        operations.audit("CRIAR_UNIDADE", "unidade_imobiliaria", entity.getId(), autorId);
        return unidade(entity);
    }

    @Override
    @Transactional
    public AtualizacaoUnidade atualizarStatusUnidade(Long empresaId, Long unidadeId, String esperado,
                                                      String novo, Long autorId) {
        var entity = em.find(UnidadeImobiliariaEntity.class, unidadeId, LockModeType.PESSIMISTIC_WRITE);
        if (entity == null) return new AtualizacaoUnidade(ResultadoStatusUnidade.NAO_ENCONTRADO, null);
        operations.project(entity.getProjetoObraId());
        if (!entity.getStatusVenda().equals(esperado))
            return new AtualizacaoUnidade(ResultadoStatusUnidade.SITUACAO_DIVERGENTE, null);
        entity.setStatusVenda(novo);
        if (!"RESERVADO".equals(novo)) entity.setReservaUsuarioId(null);
        operations.audit("UNIDADE_" + novo, "unidade_imobiliaria", unidadeId, autorId);
        return new AtualizacaoUnidade(ResultadoStatusUnidade.ATUALIZADO, unidade(entity));
    }

    @Override
    @Transactional
    public Cotacao criarCotacao(Long empresaId, Long fornecedorId, String codigo, java.math.BigDecimal proposta,
                                int prazoDias, Long autorId) {
        var supplier = em.find(FornecedorB2BEntity.class, fornecedorId, LockModeType.PESSIMISTIC_WRITE);
        if (supplier == null || !empresaId.equals(supplier.getEmpresaId()))
            throw new GestaoComplementarException(GestaoComplementarException.Codigo.NAO_ENCONTRADO, "Fornecedor não encontrado.");
        var entity = CotacaoB2BEntity.builder().empresaId(empresaId).fornecedorB2bId(fornecedorId)
                .codigoCotacao(codigo).valorProposta(proposta).prazoEntregaDias(prazoDias)
                .statusCotacao("EM_ANALISE").build();
        em.persist(entity);
        operations.audit("CRIAR_COTACAO", "cotacao_b2b", entity.getId(), autorId);
        return cotacao(entity);
    }

    private static Unidade unidade(UnidadeImobiliariaEntity entity) {
        return new Unidade(entity.getId(), entity.getProjetoObraId(), entity.getReservaUsuarioId(),
                entity.getCodigoUnidade(), entity.getAreaPrivativaM2(), entity.getValorTabela(),
                entity.getStatusVenda(), entity.getSistemaAmortizacao(), entity.getIndiceCorrecao(), entity.getDataCriacao());
    }

    private static Cotacao cotacao(CotacaoB2BEntity entity) {
        return new Cotacao(entity.getId(), entity.getEmpresaId(), entity.getFornecedorB2bId(),
                entity.getRequisicaoCompraId(), entity.getCodigoCotacao(), entity.getValorProposta(),
                entity.getPrazoEntregaDias(), entity.getStatusCotacao(), entity.getDataCriacao());
    }
}
