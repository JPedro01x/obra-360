package br.com.obra360.application.usecase;

import br.com.obra360.application.model.PaginaRegistrosArquivados;
import br.com.obra360.application.model.RegistroArquivado;
import br.com.obra360.application.port.out.RegistrosArquivadosPort;
import org.junit.jupiter.api.Test;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ListarRegistrosArquivadosTest {
    private final RegistrosArquivadosPort port = mock(RegistrosArquivadosPort.class);
    private final ListarRegistrosArquivados useCase = new ListarRegistrosArquivados(port);

    @Test void validaEmpresaCategoriaEPaginaAntesDeConsultarPersistencia() {
        assertThrows(IllegalArgumentException.class, () -> useCase.executar(null, "materiais", 0));
        assertThrows(IllegalArgumentException.class, () -> useCase.executar(0L, "materiais", 0));
        assertThrows(IllegalArgumentException.class, () -> useCase.executar(3L, "desconhecida", 0));
        assertThrows(IllegalArgumentException.class, () -> useCase.executar(3L, "materiais", -1));
        assertThrows(IllegalArgumentException.class, () -> useCase.executar(3L, "materiais", Integer.MAX_VALUE / 25 + 1));
        verifyNoInteractions(port);
    }

    @Test void paginaComTamanhoDeContratoEDelegadaAoPort() {
        var expected = new PaginaRegistrosArquivados(List.of(new RegistroArquivado(8L, "Cimento")), false);
        when(port.listar(3L, "materiais", 2, 25)).thenReturn(expected);
        assertEquals(expected, useCase.executar(3L, "materiais", 2));
        verify(port).listar(3L, "materiais", 2, 25);
    }
}
