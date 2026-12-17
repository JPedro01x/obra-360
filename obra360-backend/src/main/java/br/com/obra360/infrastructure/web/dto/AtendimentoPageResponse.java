package br.com.obra360.infrastructure.web.dto;

import br.com.obra360.application.model.AtendimentoResumo;
import java.util.List;

public record AtendimentoPageResponse(List<AtendimentoResponse> items, long total, int page, int size) {
    public static AtendimentoPageResponse from(List<AtendimentoResumo> items, long total, int page, int size) {
        return new AtendimentoPageResponse(items.stream().map(AtendimentoResponse::from).toList(), total, page, size);
    }
}
