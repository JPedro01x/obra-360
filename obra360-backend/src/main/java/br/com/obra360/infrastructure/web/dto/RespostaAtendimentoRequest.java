package br.com.obra360.infrastructure.web.dto;

import br.com.obra360.application.model.RespostaAtendimento;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RespostaAtendimentoRequest(
    @NotBlank String status,
    @NotBlank @Size(max = 4000) String resposta,
    @Min(0) long versao
) {
    public RespostaAtendimento toApplicationModel() {
        return new RespostaAtendimento(status, resposta, versao);
    }
}
