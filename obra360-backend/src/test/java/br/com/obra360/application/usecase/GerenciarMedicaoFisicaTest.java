package br.com.obra360.application.usecase;

import br.com.obra360.application.model.MedicaoFisicaComando;
import br.com.obra360.application.port.out.MedicaoFisicaMutationPort;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

class GerenciarMedicaoFisicaTest {
    @Test void createsMeasurementForAuthenticatedTenantAndActor() {
        var port = mock(MedicaoFisicaMutationPort.class);
        var useCase = new GerenciarMedicaoFisica(port);
        var command = new MedicaoFisicaComando.Nova(10L, 20L, LocalDate.parse("2026-12-01"), "Concretagem",
            new BigDecimal("2.00"), "m3", new BigDecimal("15.00"), new BigDecimal("300.00"));

        useCase.criar(1L, 7L, command);

        verify(port).criar(1L, 7L, command);
    }

    @Test void rejectsInvalidTenantBeforeCallingPersistence() {
        var port = mock(MedicaoFisicaMutationPort.class);
        var useCase = new GerenciarMedicaoFisica(port);
        var command = new MedicaoFisicaComando.Nova(10L, 20L, LocalDate.parse("2026-12-01"), "Concretagem",
            new BigDecimal("2.00"), "m3", new BigDecimal("15.00"), new BigDecimal("300.00"));

        assertThrows(IllegalArgumentException.class, () -> useCase.criar(0L, 7L, command));
    }
}
