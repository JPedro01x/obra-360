package br.com.obra360.application.usecase;

import br.com.obra360.application.model.MaterialPlanejadoNovo;
import br.com.obra360.application.port.out.ProjetoMateriaisPlanejadosPort;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

class PlanejarMaterialProjetoTest {
    @Test
    void delegatesMaterialCreationWithCompanyProjectAndActor() {
        var port = mock(ProjetoMateriaisPlanejadosPort.class);
        var useCase = new PlanejarMaterialProjeto(port);
        var material = new MaterialPlanejadoNovo(" Cimento ", new BigDecimal("12"), " sacos ");

        useCase.executar(7L, 21L, 42L, material);

        verify(port).adicionar(7L, 21L, 42L, material);
    }
}
