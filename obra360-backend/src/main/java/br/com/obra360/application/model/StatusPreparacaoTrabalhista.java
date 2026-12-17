package br.com.obra360.application.model;

import java.util.List;

public record StatusPreparacaoTrabalhista(boolean calculosLegaisAtivos, boolean envioEsocialAtivo,
    long funcionariosAtivos, List<String> preRequisitos, String observacao) {}
