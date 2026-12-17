package br.com.obra360.application.model;

import java.util.List;

public record PaginaRegistrosArquivados(List<RegistroArquivado> items, boolean hasNext) {}
