package br.com.obra360.application.model;

public record StatusMensageria(boolean habilitada, long pendentesPublicacao, long aguardandoProcessamento,
    long processados, long falhasConsumo, long atrasados, boolean requerAtencao) {}
