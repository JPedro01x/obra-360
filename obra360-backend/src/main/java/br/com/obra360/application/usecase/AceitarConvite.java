package br.com.obra360.application.usecase;

import br.com.obra360.application.port.out.ConvitesMutationPort;
import br.com.obra360.application.security.HashTokenConvite;
import java.nio.charset.StandardCharsets;
import java.util.Objects;

public final class AceitarConvite {
    private static final java.util.regex.Pattern TOKEN = java.util.regex.Pattern.compile("[A-Za-z0-9_-]{43}");
    private final ConvitesMutationPort convites;
    public AceitarConvite(ConvitesMutationPort convites) { this.convites = Objects.requireNonNull(convites); }
    public void executar(String token, String nome, String senha) {
        if (token == null || !TOKEN.matcher(token).matches() || nome == null || nome.isBlank() || nome.trim().length() > 100 ||
            senha == null || senha.length() < 12 || senha.getBytes(StandardCharsets.UTF_8).length > 72)
            throw new IllegalArgumentException("Convite, nome ou senha inválidos.");
        convites.aceitar(HashTokenConvite.sha256(token), nome.trim(), senha);
    }
}
