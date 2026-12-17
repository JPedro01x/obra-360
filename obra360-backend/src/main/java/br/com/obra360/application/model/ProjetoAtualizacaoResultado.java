package br.com.obra360.application.model;

/** Internal result needed to notify the previous project engineer after an update. */
public record ProjetoAtualizacaoResultado(ProjetoCriado projeto, Long engenheiroAnteriorId) { }
