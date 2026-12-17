package br.com.obra360.application.model;

import java.math.BigDecimal;
import java.time.LocalDate;

public record ProjetoNovo(String nome, Long engenheiroResponsavelId, BigDecimal vgvEstimado,
                          BigDecimal areaTotalM2, LocalDate dataInicio, LocalDate dataPrevisaoFim) { }
