package br.com.obra360.application.model;

public record NovaGarantiaPosVenda(
    Long unidadeImobiliariaId, Long usuarioClienteId, String codigoChamado,
    String descricaoDefeito, String categoriaDefeito
) {}
