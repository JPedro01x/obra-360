package br.com.obra360.application.model;

public record MensageriaMetricas(long pendentesPublicacao, long aguardandoProcessamento,
    long processados, long falhasConsumo, long atrasados) {}
