package br.com.obra360.application.model;

import java.util.List;

public record PaginaFalhasMensageria(List<FalhaMensageriaResumo> items, long total, int page, int size) {}
