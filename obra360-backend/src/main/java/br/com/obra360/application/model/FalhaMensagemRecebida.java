package br.com.obra360.application.model;

import java.time.OffsetDateTime;

public record FalhaMensagemRecebida(String topico, int particao, long deslocamento, String valor,
    String tipoErro, OffsetDateTime recebidoEm) {}
