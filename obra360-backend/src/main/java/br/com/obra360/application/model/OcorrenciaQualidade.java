package br.com.obra360.application.model;

import java.time.OffsetDateTime;

public record OcorrenciaQualidade(Long id, Long projetoObraId, Long responsavelId, String titulo,
    String normaRegulamentadora, String grauSeveridade, String statusPlanoAcao,
    OffsetDateTime dataCriacao) {}
