package br.com.obra360.application.usecase;

import br.com.obra360.application.model.AtribuicaoResponsaveisProjeto;
import br.com.obra360.application.model.FuncionarioAtribuicaoProjeto;
import br.com.obra360.application.port.out.AtribuirResponsaveisProjetoPort;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AtribuirResponsaveisProjetoTest {
    @Test
    void delegatesTenantProjectActorAndAssignmentsAndReturnsUpdatedCount() {
        var port = mock(AtribuirResponsaveisProjetoPort.class);
        var request = new AtribuicaoResponsaveisProjeto(33L,
                List.of(new FuncionarioAtribuicaoProjeto(55L, null)), "Alocação da equipe na obra");
        when(port.atribuir(7L, 21L, 42L, request)).thenReturn(1);
        var useCase = new AtribuirResponsaveisProjetoUseCase(port);

        assertEquals(1, useCase.executar(7L, 21L, 42L, request));
        verify(port).atribuir(7L, 21L, 42L, request);
    }
}
