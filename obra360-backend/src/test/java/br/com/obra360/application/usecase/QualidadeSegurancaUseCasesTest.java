package br.com.obra360.application.usecase;

import br.com.obra360.application.model.OcorrenciaQualidade;
import br.com.obra360.application.port.out.QualidadeSegurancaPort;
import org.junit.jupiter.api.Test;
import java.time.OffsetDateTime;
import java.util.List;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.*;

class QualidadeSegurancaUseCasesTest {
    private final QualidadeSegurancaPort port = mock(QualidadeSegurancaPort.class);

    @Test void registraOcorrenciaPeloPort() {
        var occurrence = new OcorrenciaQualidade(8L, 3L, 4L, "Falha", "NR-18", "MEDIA", "PENDENTE",
            OffsetDateTime.parse("2026-12-11T12:00:00Z"));
        when(port.registrar(occurrence)).thenReturn(occurrence);

        assertEquals(occurrence, new RegistrarOcorrenciaQualidade(port).executar(occurrence));
        verify(port).registrar(occurrence);
    }

    @Test void listaOcorrenciasDoProjetoPeloPort() {
        var occurrence = new OcorrenciaQualidade(8L, 3L, 4L, "Falha", "NR-18", "MEDIA", "PENDENTE", null);
        when(port.listarPorProjeto(3L)).thenReturn(List.of(occurrence));

        assertEquals(List.of(occurrence), new ListarOcorrenciasQualidade(port).executar(3L));
        verify(port).listarPorProjeto(3L);
    }

    @Test void atualizaStatusPeloPort() {
        var occurrence = new OcorrenciaQualidade(8L, 3L, 4L, "Falha", "NR-18", "MEDIA", "EM_ANDAMENTO", null);
        when(port.atualizarStatus(8L, "EM_ANDAMENTO")).thenReturn(occurrence);

        assertEquals(occurrence, new AtualizarStatusOcorrenciaQualidade(port).executar(8L, "EM_ANDAMENTO"));
        verify(port).atualizarStatus(8L, "EM_ANDAMENTO");
    }
}
