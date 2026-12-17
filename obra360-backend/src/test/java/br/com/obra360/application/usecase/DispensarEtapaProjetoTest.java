package br.com.obra360.application.usecase;

import br.com.obra360.application.port.out.DispensarEtapaProjetoPort;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

class DispensarEtapaProjetoTest {
    @Test
    void trimsJustificationAndDelegatesTenantAndActor() {
        var port = mock(DispensarEtapaProjetoPort.class);
        var useCase = new DispensarEtapaProjeto(port);

        useCase.executar(7, 21, "materiais", "  Compra centralizada pelo cliente.  ", 42);

        verify(port).dispensar(7, 21, "materiais", "Compra centralizada pelo cliente.", 42);
    }

    @Test
    void refusesRequiredStepsBeforeCallingPersistence() {
        var port = mock(DispensarEtapaProjetoPort.class);
        var useCase = new DispensarEtapaProjeto(port);

        var error = assertThrows(IllegalArgumentException.class,
                () -> useCase.executar(7, 21, "cronograma", "Justificativa válida", 42));

        assertEquals("Esta etapa é necessária e não pode ser dispensada.", error.getMessage());
    }

    @Test
    void rejectsBlankOrOverlongJustification() {
        var port = mock(DispensarEtapaProjetoPort.class);
        var useCase = new DispensarEtapaProjeto(port);

        assertThrows(IllegalArgumentException.class, () -> useCase.executar(7, 21, "materiais", "  ", 42));
        assertThrows(IllegalArgumentException.class,
                () -> useCase.executar(7, 21, "materiais", "x".repeat(301), 42));
    }
}
