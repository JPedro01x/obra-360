package br.com.obra360.application.usecase;

import br.com.obra360.application.model.DiagnosticoQualidadeDados;
import br.com.obra360.application.port.out.QualidadeDadosReadPort;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class DiagnosticarQualidadeDadosTest {
    @Test
    void delegatesCompanyScopedRead() {
        var port = mock(QualidadeDadosReadPort.class);
        var useCase = new DiagnosticarQualidadeDados(port);
        var expected = new DiagnosticoQualidadeDados(null, "OPERACAO", java.util.Map.of(), java.util.Map.of(), java.util.List.of(), false, "escopo");
        when(port.diagnosticar(42L)).thenReturn(expected);

        assertSame(expected, useCase.executar(42L));
        verify(port).diagnosticar(42L);
    }

    @Test
    void rejectsMissingOrInvalidCompanyBeforeReading() {
        var port = mock(QualidadeDadosReadPort.class);
        var useCase = new DiagnosticarQualidadeDados(port);

        assertThrows(IllegalArgumentException.class, () -> useCase.executar(0L));
        verifyNoInteractions(port);
    }
}
