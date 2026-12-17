package br.com.obra360.application.model;

public record MedicaoFisicaAnexoResumo(long id, String nomeArquivo, String mime, long tamanho,
                                       String sha256, long usuarioId, String criadoEm) {}
