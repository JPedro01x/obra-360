package br.com.obra360.infrastructure.persistence.adapter;

import br.com.obra360.application.port.out.EntradaEstoqueLegadaPort;
import br.com.obra360.domain.entity.ItemEstoqueEntity;
import br.com.obra360.domain.entity.MovimentacaoEstoqueEntity;
import br.com.obra360.domain.exception.RecursoNaoEncontradoException;
import br.com.obra360.domain.repository.MovimentacaoEstoqueRepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
@RequiredArgsConstructor
public class EntradaEstoqueLegadaJpaAdapter implements EntradaEstoqueLegadaPort {
    private final EntityManager em;
    private final MovimentacaoEstoqueRepository movimentacoes;
    private final KafkaTemplate<String, Object> kafka;

    @Override
    @Transactional
    public Movimentacao registrar(Long empresaId, Long usuarioId, Entrada entrada) {
        var item = em.createQuery(
            "select i from ItemEstoqueEntity i where i.empresaId=:empresa and i.sku=:sku", ItemEstoqueEntity.class)
            .setParameter("empresa", empresaId).setParameter("sku", entrada.sku())
            .setLockMode(LockModeType.PESSIMISTIC_WRITE).getResultList().stream().findFirst()
            .orElseThrow(() -> new RecursoNaoEncontradoException("Item de SKU '" + entrada.sku()
                + "' não encontrado para esta empresa."));
        var novoSaldo = item.getQuantidadeAtual().add(entrada.quantidade());
        item.setQuantidadeAtual(novoSaldo);
        var row = movimentacoes.save(MovimentacaoEstoqueEntity.builder()
            .itemEstoqueId(item.getId()).usuarioId(usuarioId).tipoMovimentacao("ENTRADA_NFE")
            .quantidade(entrada.quantidade()).valorTotal(entrada.valorTotal()).chaveNfe44Digitos(entrada.chaveNfe44Digitos())
            .build());
        try {
            kafka.send("obra360.estoque.eventos", item.getSku(), Map.of(
                "evento", "EstoqueAtualizadoEvent", "empresa_id", empresaId, "item_id", item.getId(),
                "sku", item.getSku(), "novo_saldo", novoSaldo, "chave_nfe", entrada.chaveNfe44Digitos()));
        } catch (RuntimeException ignored) {
            // The legacy notification is best effort.
        }
        return new Movimentacao(row.getId(), row.getItemEstoqueId(), row.getUsuarioId(), row.getOrdemServicoId(),
            row.getChaveOperacao(), row.getTipoMovimentacao(), row.getQuantidade(), row.getValorTotal(),
            row.getChaveNfe44Digitos(), null, row.getDataMovimentacao());
    }
}
