package br.com.obra360.application.usecase;

import br.com.obra360.application.model.NovoConvitePersistencia;
import br.com.obra360.application.port.out.ConvitesMutationPort;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Clock;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.HexFormat;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ConvitesMutationUseCasesTest {
    private final ConvitesMutationPort port = mock(ConvitesMutationPort.class);
    private final Clock clock = Clock.fixed(Instant.parse("2026-12-11T12:00:00Z"), ZoneOffset.UTC);

    @Test void criaTokenComHashEExpiracaoDe48HorasSemEnviarTokenEmClaroAoPort() throws Exception {
        when(port.criar(any())).thenReturn("convite-id");
        var useCase = new CriarConvite(port, clock);
        var result = useCase.executar(7L, " Pessoa@Empresa.test ", "CLIENTE", 19L);

        var captor = ArgumentCaptor.forClass(NovoConvitePersistencia.class);
        verify(port).criar(captor.capture());
        var saved = captor.getValue();
        String expectedHash = HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
            .digest(result.token().getBytes(StandardCharsets.UTF_8)));
        assertEquals("convite-id", result.id());
        assertEquals("pessoa@empresa.test", saved.email());
        assertEquals(expectedHash, saved.tokenHash());
        assertNotEquals(result.token(), saved.tokenHash());
        assertEquals(OffsetDateTime.parse("2026-12-11T12:00:00Z"), saved.criadoEm());
        assertEquals(OffsetDateTime.parse("2026-12-13T12:00:00Z"), saved.expiraEm());
        assertEquals(19L, saved.operadorId());
    }

    @Test void perfilNaoPermitidoNaoChegaAoAdaptador() {
        var useCase = new CriarConvite(port, clock);
        assertThrows(IllegalArgumentException.class, () -> useCase.executar(7L, "pessoa@empresa.test", "ROOT", 19L));
        verifyNoInteractions(port);
    }

    @Test void revogacaoEConfirmacaoValidamIdentificadoresEDelegam() {
        var revoke = new RevogarConvite(port);
        assertThrows(IllegalArgumentException.class, () -> revoke.executar(null, "abc", 19L));
        revoke.executar(7L, "invite-id", 19L);
        revoke.executar(7L, "x".repeat(80), 19L);
        verify(port).revogar(7L, "invite-id", 19L);
        verify(port).revogar(7L, "x".repeat(80), 19L);

        var accept = new AceitarConvite(port);
        assertThrows(IllegalArgumentException.class, () -> accept.executar("invalid", "Nome", "SenhaSegura123!"));
        accept.executar("A".repeat(43), " Nome Convidado ", "SenhaSegura123!");
        verify(port).aceitar(anyString(), eq("Nome Convidado"), eq("SenhaSegura123!"));
    }
}
