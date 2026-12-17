package br.com.obra360.application.usecase;

import br.com.obra360.application.model.ProjetoObra;
import br.com.obra360.application.port.out.ProjetosObraPort;
import org.junit.jupiter.api.Test;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ProjetoObraUseCasesTest {
    private final ProjetosObraPort port = mock(ProjetosObraPort.class);

    @Test void listaTodosDelegaAoPort() {
        var rows = List.of(projeto(1L, 10L));
        when(port.listarTodos()).thenReturn(rows);
        assertEquals(rows, new ListarProjetosObra(port).executar());
    }

    @Test void listaPorEmpresaDelegaEmpresa() {
        var rows = List.of(projeto(2L, 20L));
        when(port.listarPorEmpresa(20L)).thenReturn(rows);
        assertEquals(rows, new ListarProjetosObraPorEmpresa(port).executar(20L));
    }

    @Test void buscarPreservaAusenciaParaControllerResponder404() {
        var row = projeto(3L, 30L);
        when(port.buscar(3L)).thenReturn(Optional.of(row));
        when(port.buscar(4L)).thenReturn(Optional.empty());
        var useCase = new BuscarProjetoObra(port);
        assertEquals(Optional.of(row), useCase.executar(3L));
        assertTrue(useCase.executar(4L).isEmpty());
    }

    @Test void cadastrarDelegaModeloAoPort() {
        var input = projeto(null, 40L);
        var saved = projeto(5L, 40L);
        when(port.salvar(input)).thenReturn(saved);
        assertEquals(saved, new CadastrarProjetoObra(port).executar(input));
        verify(port).salvar(input);
    }

    private ProjetoObra projeto(Long id, Long empresaId) {
        return new ProjetoObra(id, empresaId, 9L, "Projeto de teste", new BigDecimal("125000.00"),
            new BigDecimal("800.50"), LocalDate.parse("2026-12-01"), LocalDate.parse("2027-12-01"),
            OffsetDateTime.parse("2026-12-11T12:00:00Z"), false);
    }
}
