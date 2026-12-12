package br.com.obra360.application.service;

import br.com.obra360.application.port.out.CatalogoCronogramaPort;
import br.com.obra360.application.port.out.CronogramaPort.Etapa;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class CronogramaDomainServiceTest {
    private final CatalogoCronogramaPort catalogo = mock(CatalogoCronogramaPort.class);
    private final CronogramaDomainService service = new CronogramaDomainService(catalogo);

    @Test
    void calculaMediaDoProgressoDoProjeto() {
        when(catalogo.listar(10L)).thenReturn(List.of(etapa(1L, "100.00"), etapa(2L, "50.00")));
        assertEquals(new BigDecimal("75.00"), service.calcularProgressoGeralProjeto(10L));
    }

    @Test
    void retornaEtapaAtualizada() {
        var atualizada = etapa(1L, "80.00");
        when(catalogo.atualizarProgresso(1L, atualizada.percentualExecutado())).thenReturn(atualizada);
        assertEquals(atualizada, service.atualizarProgressoEtapa(1L, atualizada.percentualExecutado()));
    }

    private Etapa etapa(Long id, String percentual) {
        return new Etapa(id, 10L, "Etapa " + id, id.intValue(), null, null, new BigDecimal(percentual), null);
    }
}
