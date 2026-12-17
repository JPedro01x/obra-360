package br.com.obra360.application.model;

import java.util.List;

public record PaginaDocumentosRh(List<DocumentoRhResumo> items, long total, int page, int size) { }
