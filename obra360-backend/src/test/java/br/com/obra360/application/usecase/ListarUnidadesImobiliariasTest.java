package br.com.obra360.application.usecase;

import br.com.obra360.application.model.UnidadeImobiliariaResumo;
import br.com.obra360.application.port.out.UnidadeImobiliariaReadPort;
import org.junit.jupiter.api.Test;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ListarUnidadesImobiliariasTest {
    private final UnidadeImobiliariaReadPort port = mock(UnidadeImobiliariaReadPort.class);
    private final ListarUnidadesImobiliarias useCase = new ListarUnidadesImobiliarias(port);

    @Test void listaUnidadesNoEscopoDaEmpresa() {
        var expected = List.<UnidadeImobiliariaResumo>of();
        when(port.listarPorProjeto(7L, 12L)).thenReturn(expected);
        assertSame(expected, useCase.executar(7L, 12L));
        verify(port).listarPorProjeto(7L, 12L);
    }

    @Test void rejeitaEmpresaOuProjetoInvalidoSemConsultarPorta() {
        assertThrows(IllegalArgumentException.class, () -> useCase.executar(0, 12));
        assertThrows(IllegalArgumentException.class, () -> useCase.executar(7, -1));
        verifyNoInteractions(port);
    }
}
