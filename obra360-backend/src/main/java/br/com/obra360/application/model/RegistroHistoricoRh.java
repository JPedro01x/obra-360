package br.com.obra360.application.model;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;

public record RegistroHistoricoRh(Long id, Long funcionarioId, Long usuarioId, String responsavel,
                                  String tipo, String motivo, LocalDate dataReferencia,
                                  OffsetDateTime registradoEm, List<String> camposAlterados,
                                  Object anterior, Object atual) { }
