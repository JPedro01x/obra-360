package br.com.obra360.application.model;

import java.time.OffsetDateTime;

public record DocumentoProjeto(Long id, Long projetoObraId, String titulo, String tipoDocumento,
    String nomeArquivo, String urlArmazenamento, String hashArquivoSha256, Integer versao,
    OffsetDateTime dataCriacao, boolean arquivado) {}
