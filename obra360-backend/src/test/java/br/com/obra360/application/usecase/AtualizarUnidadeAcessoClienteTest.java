package br.com.obra360.application.usecase;

import br.com.obra360.application.port.out.ProjetoAcessoClientePort;
import org.junit.jupiter.api.Test;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

class AtualizarUnidadeAcessoClienteTest {
    @Test
    void delegatesAccessUnitChangeWithTenantProjectAccessAndActor() {
        var port = mock(ProjetoAcessoClientePort.class);
        var useCase = new AtualizarUnidadeAcessoCliente(port);

        useCase.executar(7L, 21L, 34L, 55L, 42L);

        verify(port).atualizarUnidade(7L, 21L, 34L, 55L, 42L);
    }
}
