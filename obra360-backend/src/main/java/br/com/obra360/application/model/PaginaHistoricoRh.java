package br.com.obra360.application.model;

import java.util.List;

public record PaginaHistoricoRh(List<RegistroHistoricoRh> items, long total, int page, int size) { }
