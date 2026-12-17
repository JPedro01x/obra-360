package br.com.obra360.application.model;

import java.time.LocalDate;
import java.time.OffsetDateTime;

public record DocumentoRhResumo(
        Long id, Long empresaId, OffsetDateTime criadoEm, long versao, Long funcionarioId, Long usuarioId,
        String grupo, Integer numeroVersao, Long documentoAnteriorId, String titulo, String categoria,
        String nomeArquivo, String tipoArquivo, Long tamanho, String sha256, LocalDate dataValidade,
        Boolean arquivado) { }
