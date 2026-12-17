package br.com.obra360.application.model;

import java.time.OffsetDateTime;

public record AtendimentoResumo(Long id, Long empresaId, Long usuarioId, String categoria,
    String assunto, String descricao, String status, String resposta, OffsetDateTime criadoEm,
    OffsetDateTime atualizadoEm, long versao) {}
