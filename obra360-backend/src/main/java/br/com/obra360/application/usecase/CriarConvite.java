package br.com.obra360.application.usecase;

import br.com.obra360.application.model.ConviteCriado;
import br.com.obra360.application.model.NovoConvitePersistencia;
import br.com.obra360.application.port.out.ConvitesMutationPort;
import br.com.obra360.application.security.HashTokenConvite;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.OffsetDateTime;
import java.util.Base64;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;

public final class CriarConvite {
    private static final Set<String> PERFIS = Set.of("SUPER_ADMIN","RH","GERENTE_OBRA","ENGENHEIRO","ARQUITETO","MESTRE_OBRA","ALMOXARIFE","FINANCEIRO","AUDITOR","INCORPORADOR","CLIENTE","FORNECEDOR","CORRETOR","LOCADOR_MAQUINAS","INVESTIDOR","COLABORADOR");
    private static final SecureRandom RANDOM = new SecureRandom();
    private final ConvitesMutationPort convites;
    private final Clock clock;
    public CriarConvite(ConvitesMutationPort convites, Clock clock) { this.convites = Objects.requireNonNull(convites); this.clock = Objects.requireNonNull(clock); }

    public ConviteCriado executar(Long empresaId, String email, String perfil, Long operadorId) {
        if (empresaId == null || empresaId <= 0 || operadorId == null || operadorId <= 0 || email == null || perfil == null || !PERFIS.contains(perfil))
            throw new IllegalArgumentException("Empresa, responsável, e-mail ou perfil inválido.");
        String normalizedEmail = email.trim().toLowerCase(Locale.ROOT);
        if (normalizedEmail.isBlank() || normalizedEmail.length() > 120 || !normalizedEmail.matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$"))
            throw new IllegalArgumentException("E-mail inválido.");
        byte[] bytes = new byte[32]; RANDOM.nextBytes(bytes);
        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        OffsetDateTime created = OffsetDateTime.now(clock);
        String id = convites.criar(new NovoConvitePersistencia(empresaId, normalizedEmail, perfil,
            HashTokenConvite.sha256(token), created, created.plusHours(48), operadorId));
        return new ConviteCriado(id, token);
    }
}
