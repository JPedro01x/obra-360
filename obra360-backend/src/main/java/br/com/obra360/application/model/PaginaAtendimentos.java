package br.com.obra360.application.model;

import java.util.List;

public record PaginaAtendimentos(List<AtendimentoResumo> items, long total, int page, int size) {}
