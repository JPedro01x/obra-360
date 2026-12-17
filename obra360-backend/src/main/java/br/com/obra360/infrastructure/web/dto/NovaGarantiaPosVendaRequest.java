package br.com.obra360.infrastructure.web.dto;

import br.com.obra360.application.model.NovaGarantiaPosVenda;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record NovaGarantiaPosVendaRequest(
    @NotNull @Positive Long unidadeImobiliariaId,
    @NotNull @Positive Long usuarioClienteId,
    @Size(max = 30) String codigoChamado,
    @NotBlank String descricaoDefeito,
    @NotBlank String categoriaDefeito
) {
    public NovaGarantiaPosVenda toApplicationModel() {
        return new NovaGarantiaPosVenda(unidadeImobiliariaId, usuarioClienteId, codigoChamado,
            descricaoDefeito, categoriaDefeito);
    }
}
