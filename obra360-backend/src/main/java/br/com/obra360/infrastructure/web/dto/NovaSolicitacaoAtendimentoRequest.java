package br.com.obra360.infrastructure.web.dto;

import br.com.obra360.application.model.NovaSolicitacaoAtendimento;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record NovaSolicitacaoAtendimentoRequest(
    @NotBlank String categoria,
    @NotBlank @Size(max = 150) String assunto,
    @NotBlank @Size(max = 4000) String descricao
) {
    public NovaSolicitacaoAtendimento toApplicationModel() {
        return new NovaSolicitacaoAtendimento(categoria, assunto, descricao);
    }
}
