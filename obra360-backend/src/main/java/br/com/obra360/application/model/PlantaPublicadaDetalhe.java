package br.com.obra360.application.model;

import br.com.obra360.application.service.ModeloDocumento;

public record PlantaPublicadaDetalhe(Long id, String nome, Integer revisao, ModeloDocumento documento) { }
