package br.com.obra360.application.model;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;

public record ProjetoCriado(Long id, Long empresaId, Long engenheiroResponsavelId, String nome,
                            BigDecimal vgvEstimado, BigDecimal areaTotalM2, LocalDate dataInicio,
                            LocalDate dataPrevisaoFim, OffsetDateTime dataCriacao, boolean arquivado) { }
