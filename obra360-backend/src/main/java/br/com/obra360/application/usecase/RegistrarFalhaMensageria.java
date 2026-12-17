package br.com.obra360.application.usecase;

import br.com.obra360.application.model.FalhaMensagemRecebida;
import br.com.obra360.application.model.FalhaMensageriaRegistro;
import br.com.obra360.application.port.out.MensageriaQuarentenaPort;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Clock;
import java.time.OffsetDateTime;
import java.util.HexFormat;
import java.util.Objects;
import java.util.UUID;

public final class RegistrarFalhaMensageria {
    private static final java.util.regex.Pattern EVENT_ID = java.util.regex.Pattern.compile("[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}");
    private final MensageriaQuarentenaPort quarentena;
    private final Clock clock;

    public RegistrarFalhaMensageria(MensageriaQuarentenaPort quarentena, Clock clock) {
        this.quarentena = Objects.requireNonNull(quarentena);
        this.clock = Objects.requireNonNull(clock);
    }

    public void executar(FalhaMensagemRecebida mensagem) {
        if (mensagem == null || mensagem.topico() == null || mensagem.topico().isBlank() || mensagem.topico().length() > 249 ||
            mensagem.particao() < 0 || mensagem.deslocamento() < 0)
            throw new IllegalArgumentException("Metadados da mensagem Kafka são inválidos.");
        String valor = Objects.toString(mensagem.valor(), "");
        String hash = sha256(valor);
        String id = UUID.nameUUIDFromBytes((mensagem.topico() + ":" + mensagem.particao() + ":" + mensagem.deslocamento() + ":" + hash)
            .getBytes(StandardCharsets.UTF_8)).toString();
        String tipo = mensagem.tipoErro() == null || mensagem.tipoErro().isBlank() ? "Erro" : mensagem.tipoErro();
        tipo = tipo.substring(0, Math.min(160, tipo.length()));
        String eventoId = EVENT_ID.matcher(valor).matches() ? valor : null;
        OffsetDateTime criadoEm = mensagem.recebidoEm() == null ? OffsetDateTime.now(clock) : mensagem.recebidoEm();
        quarentena.registrar(new FalhaMensageriaRegistro(id, eventoId, mensagem.topico(), mensagem.particao(),
            mensagem.deslocamento(), hash, tipo, criadoEm));
    }

    private static String sha256(String value) {
        try { return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8))); }
        catch (NoSuchAlgorithmException impossible) { throw new IllegalStateException("SHA-256 indisponível.", impossible); }
    }
}
