package br.com.obra360.application.usecase;

import br.com.obra360.application.model.MensageriaMetricas;
import br.com.obra360.application.port.out.MensageriaStatusPort;
import org.junit.jupiter.api.Test;
import java.time.Clock;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ConsultarStatusMensageriaTest {
    private final MensageriaStatusPort port = mock(MensageriaStatusPort.class);
    private final Clock clock = Clock.fixed(Instant.parse("2026-12-11T12:00:00Z"), ZoneOffset.UTC);
    private final ConsultarStatusMensageria useCase = new ConsultarStatusMensageria(port, clock);

    @Test void calculaAtencaoComFilaParadaEUsaCorteDeCincoMinutos() {
        var cut = OffsetDateTime.parse("2026-12-11T11:55:00Z");
        when(port.consultar(7L, cut)).thenReturn(new MensageriaMetricas(2, 3, 4, 0, 0));
        var result = useCase.executar(7L, false);
        assertFalse(result.habilitada());
        assertTrue(result.requerAtencao());
        assertEquals(2, result.pendentesPublicacao());
        verify(port).consultar(7L, cut);
    }

    @Test void falhasEEventosAtrasadosRequeremAtencaoMesmoComFilaHabilitada() {
        when(port.consultar(eq(7L), any())).thenReturn(new MensageriaMetricas(0, 0, 0, 1, 0));
        assertTrue(useCase.executar(7L, true).requerAtencao());
    }

    @Test void exigeEmpresaValidaAntesDeConsultarAdaptador() {
        assertThrows(IllegalArgumentException.class, () -> useCase.executar(null, true));
        assertThrows(IllegalArgumentException.class, () -> useCase.executar(0L, true));
        verifyNoInteractions(port);
    }
}
