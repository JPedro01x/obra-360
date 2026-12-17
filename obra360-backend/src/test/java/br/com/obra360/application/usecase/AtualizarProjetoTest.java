package br.com.obra360.application.usecase;

import br.com.obra360.application.model.ProjetoCriado;
import br.com.obra360.application.model.ProjetoNovo;
import br.com.obra360.application.model.ProjetoAtualizacaoResultado;
import br.com.obra360.application.port.out.ProjetoAtualizacaoPort;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.Mockito.*;

class AtualizarProjetoTest {
    @Test
    void updatesThroughPortAndNotifiesOldAndNewEngineerWhenResponsibilityChanges() {
        ProjetoAtualizacaoPort port = mock(ProjetoAtualizacaoPort.class);
        NotificacaoService notifications = mock(NotificacaoService.class);
        var result = new ProjetoCriado(21L, 7L, 8L, "Casa Nova", BigDecimal.TEN,
                BigDecimal.valueOf(100), LocalDate.now(), LocalDate.now().plusDays(30),
                OffsetDateTime.parse("2026-12-10T12:00:00Z"), false);
        when(port.atualizar(7L, 42L, 21L, normalizedRequest())).thenReturn(
                new ProjetoAtualizacaoResultado(result, 9L));
        var useCase = new AtualizarProjeto(port, notifications);

        ProjetoCriado updated = useCase.executar(7L, 42L, 21L, request());

        assertSame(result, updated);
        verify(port).atualizar(7L, 42L, 21L, normalizedRequest());
        String event = "projeto:21:responsavel:9:8";
        verify(notifications).sendOnce(7L, 9L, event + ":anterior",
                "Sua responsabilidade pelo projeto Casa Nova foi encerrada.");
        verify(notifications).notifyProject(21L, 42L, event + ":novo",
                "Você foi definido como engenheiro responsável pelo projeto Casa Nova.",
                java.util.Set.of("SUPER_ADMIN", "GERENTE_OBRA", "ENGENHEIRO"));
    }

    private static ProjetoNovo request() {
        return new ProjetoNovo(" Casa Nova ", 8L, BigDecimal.TEN, BigDecimal.valueOf(100),
                LocalDate.now(), LocalDate.now().plusDays(30));
    }

    private static ProjetoNovo normalizedRequest() {
        return new ProjetoNovo("Casa Nova", 8L, BigDecimal.TEN, BigDecimal.valueOf(100),
                LocalDate.now(), LocalDate.now().plusDays(30));
    }
}
