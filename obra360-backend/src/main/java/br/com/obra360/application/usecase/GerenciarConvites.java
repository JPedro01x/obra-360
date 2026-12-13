package br.com.obra360.application.usecase;

import br.com.obra360.application.exception.ConvitesException;
import br.com.obra360.application.port.out.ConvitesPort;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.OffsetDateTime;
import java.util.Base64;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

public class GerenciarConvites {
    public record ConviteCriado(String id, String token) {}
    private static final Set<String> PERFIS = Set.of("SUPER_ADMIN", "RH", "GERENTE_OBRA", "ENGENHEIRO", "ARQUITETO",
            "MESTRE_OBRA", "ALMOXARIFE", "FINANCEIRO", "AUDITOR", "INCORPORADOR", "CLIENTE", "FORNECEDOR",
            "CORRETOR", "LOCADOR_MAQUINAS", "INVESTIDOR", "COLABORADOR");
    private final ConvitesPort port;
    private final SecureRandom random = new SecureRandom();

    public GerenciarConvites(ConvitesPort port) { this.port = port; }

    public List<ConvitesPort.Convite> listar(Long empresaId) { return port.listar(empresaId); }

    public ConviteCriado criar(Long empresaId, Long usuarioId, String email, String perfil) {
        if (email == null || email.isBlank() || perfil == null || !PERFIS.contains(perfil))
            throw new ConvitesException(ConvitesException.Codigo.INVALIDO, "E-mail ou perfil inválido.");
        String normalizedEmail = email.trim().toLowerCase(Locale.ROOT);
        String token = gerarToken();
        OffsetDateTime criadoEm = OffsetDateTime.now();
        var novo = new ConvitesPort.Novo(UUID.randomUUID().toString(), empresaId, normalizedEmail, perfil,
                hash(token), criadoEm, criadoEm.plusHours(48), usuarioId);
        switch (port.criar(novo)) {
            case EMAIL_INDISPONIVEL -> throw new ConvitesException(ConvitesException.Codigo.CONFLITO,
                    "E-mail indisponível para um novo convite.");
            case CONVITE_ATIVO -> throw new ConvitesException(ConvitesException.Codigo.CONFLITO,
                    "Já há convite ativo para este e-mail.");
            case LIMITE_ATINGIDO -> throw new ConvitesException(ConvitesException.Codigo.CONFLITO,
                    "O limite de 20 convites ativos foi atingido.");
            case CRIADO -> { return new ConviteCriado(novo.id(), token); }
        }
        throw new IllegalStateException("Resultado de criação de convite não tratado.");
    }

    public void revogar(String conviteId, Long empresaId, Long usuarioId) {
        if (!port.revogar(conviteId, empresaId, usuarioId))
            throw new ConvitesException(ConvitesException.Codigo.NAO_ENCONTRADO, "Convite não encontrado.");
    }

    public void aceitar(String token, String nome, String senha) {
        if (senha.getBytes(StandardCharsets.UTF_8).length > 72)
            throw new ConvitesException(ConvitesException.Codigo.INVALIDO, "Senha excede o limite em bytes.");
        if (port.aceitar(hash(token), nome.trim(), senha, OffsetDateTime.now()) == ConvitesPort.Aceite.INVALIDO)
            throw new ConvitesException(ConvitesException.Codigo.INVALIDO, "Convite inválido ou expirado.");
    }

    private String gerarToken() {
        byte[] bytes = new byte[32];
        random.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private static String hash(String value) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                    .digest(value.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException ex) { throw new IllegalStateException(ex); }
    }
}
