package br.com.obra360.application.model;

public record MedicaoFisicaHistoricoEvento(long id, long usuarioId, String usuario,
                                            String acao, String statusAnterior, String statusNovo,
                                            String ocorridoEm) {}
