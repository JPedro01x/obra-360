package br.com.obra360.application.usecase;

import br.com.obra360.application.exception.ConfirmacaoArquivamentoInvalidaException;
import br.com.obra360.application.model.ProjetoParaArquivamento;
import br.com.obra360.application.port.out.ProjetoArquivamentoPort;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

class ArquivarProjetoTest {
    @Test
    void archivesThroughPortAfterExactTrimmedConfirmation() {
        ProjetoArquivamentoPort port = mock(ProjetoArquivamentoPort.class);
        when(port.buscar(7L, 21L)).thenReturn(new ProjetoParaArquivamento(21L, "Obra Alfa", false));
        var useCase = new ArquivarProjeto(port);

        useCase.executar(7L, 21L, " Obra Alfa ", 42L);

        verify(port).arquivar(7L, 21L, 42L);
    }

    @Test
    void rejectsWrongConfirmationWithoutArchiving() {
        ProjetoArquivamentoPort port = mock(ProjetoArquivamentoPort.class);
        when(port.buscar(7L, 21L)).thenReturn(new ProjetoParaArquivamento(21L, "Obra Alfa", false));
        var useCase = new ArquivarProjeto(port);

        assertThrows(ConfirmacaoArquivamentoInvalidaException.class,
                () -> useCase.executar(7L, 21L, "obra alfa", 42L));

        verify(port, never()).arquivar(anyLong(), anyLong(), anyLong());
    }

    @Test
    void archiveIsIdempotentAfterConfirmation() {
        ProjetoArquivamentoPort port = mock(ProjetoArquivamentoPort.class);
        when(port.buscar(7L, 21L)).thenReturn(new ProjetoParaArquivamento(21L, "Obra Alfa", true));
        var useCase = new ArquivarProjeto(port);

        useCase.executar(7L, 21L, "Obra Alfa", 42L);

        verify(port, never()).arquivar(anyLong(), anyLong(), anyLong());
    }
}
