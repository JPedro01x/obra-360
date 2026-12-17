package br.com.obra360.application.usecase;

import br.com.obra360.application.model.MaterialPlanejadoNovo;
import br.com.obra360.application.port.out.ProjetoMateriaisPlanejadosPort;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

class AtualizarMaterialPlanejadoProjetoTest {
    @Test
    void delegatesMaterialUpdateWithCompanyProjectMaterialAndActor() {
        var port = mock(ProjetoMateriaisPlanejadosPort.class);
        var useCase = new AtualizarMaterialPlanejadoProjeto(port);
        var material = new MaterialPlanejadoNovo("Cimento CP III", new BigDecimal("15"), "sacos");

        useCase.executar(7L, 21L, 34L, 42L, material);

        verify(port).atualizar(7L, 21L, 34L, 42L, material);
    }
}
