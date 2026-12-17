package br.com.obra360.application.usecase;

import br.com.obra360.application.port.out.ReservarUnidadeImobiliariaPort;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

class ReservarUnidadeCorretorTest {
    @Test void reservaValidaIdentificadoresAntesDeDelegar() {
        var port = mock(ReservarUnidadeImobiliariaPort.class);
        var useCase = new ReservarUnidadeCorretor(port);

        assertThrows(IllegalArgumentException.class, () -> useCase.executar(1, 2, 0));
        verifyNoInteractions(port);

        useCase.executar(1, 2, 3);
        verify(port).reservar(1, 2, 3);
    }
}
