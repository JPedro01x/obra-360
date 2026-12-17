package br.com.obra360.application.usecase;

import br.com.obra360.application.model.NovoContratoServico;
import br.com.obra360.application.port.out.ContratoServicoPort;
import org.junit.jupiter.api.Test;
import java.math.BigDecimal;
import java.time.LocalDate;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class GerenciarContratosServicoTest {
    private final ContratoServicoPort port = mock(ContratoServicoPort.class);
    private final GerenciarContratosServico useCase = new GerenciarContratosServico(port);

    @Test void criaContratoValidadoEDelegaAoPort() {
        var input = new NovoContratoServico(10L, 20L, " CT-001 ", new BigDecimal("1000.00"), null, null,
            null, LocalDate.of(2026, 1, 1), LocalDate.of(2026, 2, 1));
        when(port.cadastrar(7L, input)).thenReturn(null);
        assertNull(useCase.cadastrar(7L, input));
        verify(port).cadastrar(7L, input);
    }

    @Test void recusaDataInvertidaEIdsInvalidos() {
        var invalid = new NovoContratoServico(10L, 20L, "CT-001", BigDecimal.ONE, null, null, null,
            LocalDate.of(2026, 2, 1), LocalDate.of(2026, 1, 1));
        assertThrows(IllegalArgumentException.class, () -> useCase.cadastrar(7L, invalid));
        assertThrows(IllegalArgumentException.class, () -> useCase.listarPorProjeto(7L, 0));
        verifyNoInteractions(port);
    }
}
