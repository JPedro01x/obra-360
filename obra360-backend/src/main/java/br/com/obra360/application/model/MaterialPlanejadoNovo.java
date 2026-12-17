package br.com.obra360.application.model;

import java.math.BigDecimal;

public record MaterialPlanejadoNovo(String nome, BigDecimal quantidade, String unidade) {
    public MaterialPlanejadoNovo {
        nome = nome.trim();
        unidade = unidade.trim();
    }
}
