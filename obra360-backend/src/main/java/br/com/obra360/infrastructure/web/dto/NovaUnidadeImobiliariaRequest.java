package br.com.obra360.infrastructure.web.dto;

import br.com.obra360.application.model.NovaUnidadeImobiliaria;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

public record NovaUnidadeImobiliariaRequest(
    @NotNull @Positive Long projetoObraId,
    @Positive Long reservaUsuarioId,
    @NotBlank @Size(max = 30) String codigoUnidade,
    @NotNull @DecimalMin(value = "0", inclusive = false) BigDecimal areaPrivativaM2,
    @NotNull @DecimalMin("0") BigDecimal valorTabela,
    String statusVenda,
    String sistemaAmortizacao,
    String indiceCorrecao
) {
    public NovaUnidadeImobiliaria toApplicationModel() {
        return new NovaUnidadeImobiliaria(projetoObraId, reservaUsuarioId, codigoUnidade,
            areaPrivativaM2, valorTabela, statusVenda, sistemaAmortizacao, indiceCorrecao);
    }
}
