package br.com.obra360.application.model;

public record WorkspaceOptionsQuery(String recurso, String termo, Long projetoObraId,
    Long contratoServicoId, Long ordemServicoId) {}
