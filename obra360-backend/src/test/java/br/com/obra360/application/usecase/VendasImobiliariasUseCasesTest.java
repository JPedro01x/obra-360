package br.com.obra360.application.usecase;

import br.com.obra360.application.model.*;
import br.com.obra360.application.port.out.VendasImobiliariasPort;
import org.junit.jupiter.api.Test;
import java.math.BigDecimal;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class VendasImobiliariasUseCasesTest {
    private final VendasImobiliariasPort port = mock(VendasImobiliariasPort.class);

    @Test void cadastrarUnidadeValidaDadosEDelega() {
        var input = new NovaUnidadeImobiliaria(10L, null, "A-101", BigDecimal.TEN, BigDecimal.ZERO, null, null, null);
        var saved = new UnidadeImobiliariaResumo(1L, 10L, null, "A-101", BigDecimal.TEN, BigDecimal.ZERO,
            "DISPONIVEL", null, null, null);
        when(port.cadastrarUnidade(3L, input)).thenReturn(saved);
        assertSame(saved, new CadastrarUnidadeImobiliaria(port).executar(3L, input));
        verify(port).cadastrarUnidade(3L, input);
    }

    @Test void abrirGarantiaValidaDadosObrigatorios() {
        var input = new NovaGarantiaPosVenda(1L, 2L, null, "Infiltração", "ESTRUTURA");
        var saved = new GarantiaPosVendaResumo(4L, 1L, 2L, "GAR-12345678", "Infiltração", "ESTRUTURA",
            "ABERTO", null, null, null, null, null, null, null, null, null);
        when(port.abrirGarantia(3L, input)).thenReturn(saved);
        assertSame(saved, new AbrirGarantiaPosVenda(port).executar(3L, input));
        assertThrows(IllegalArgumentException.class, () -> new AbrirGarantiaPosVenda(port).executar(3L,
            new NovaGarantiaPosVenda(1L, 2L, null, " ", "ESTRUTURA")));
    }

    @Test void listarGarantiasRejeitaIdentificadoresInvalidos() {
        var useCase = new ListarGarantiasPosVenda(port);
        when(port.listarGarantias(3L, 1L)).thenReturn(List.of());
        assertTrue(useCase.executar(3L, 1L).isEmpty());
        assertThrows(IllegalArgumentException.class, () -> useCase.executar(0, 1));
        verify(port).listarGarantias(3L, 1L);
    }
}
