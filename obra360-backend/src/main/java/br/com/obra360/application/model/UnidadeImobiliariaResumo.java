package br.com.obra360.application.model;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

/** Dados de leitura da unidade, sem expor a entidade de persistência à API. */
public record UnidadeImobiliariaResumo(
    Long id,
    Long projetoObraId,
    Long reservaUsuarioId,
    String codigoUnidade,
    BigDecimal areaPrivativaM2,
    BigDecimal valorTabela,
    String statusVenda,
    String sistemaAmortizacao,
    String indiceCorrecao,
    OffsetDateTime dataCriacao
) {}
