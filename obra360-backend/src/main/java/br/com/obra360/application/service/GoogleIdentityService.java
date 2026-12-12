package br.com.obra360.application.service;

import br.com.obra360.application.port.out.AcessoGooglePort;
import br.com.obra360.application.port.out.AcessoGooglePort.Conta;
import br.com.obra360.application.port.out.AcessoGooglePort.ContasBloqueadas;
import br.com.obra360.application.port.out.VerificarIdentidadeGooglePort;
import br.com.obra360.application.port.out.VerificarIdentidadeGooglePort.Identidade;
import java.time.OffsetDateTime;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

public record GoogleIdentityService(VerificarIdentidadeGooglePort verifier, AcessoGooglePort access) {
    public enum Motivo { SEM_AUTORIZACAO, CONTA_INDISPONIVEL, EMAIL_DIFERENTE, OUTRA_IDENTIDADE }

    public static final class Falha extends RuntimeException {
        private final Motivo motivo;

        public Falha(Motivo motivo) {
            this.motivo = motivo;
        }

        public Motivo motivo() {
            return motivo;
        }
    }

    public boolean available() {
        return verifier.available();
    }

    public Map<String, String> login(String credential, String nonce) {
        var identity = verifier.verify(credential, nonce);
        return access.emTransacao(accounts -> {
            var account = accounts.porSubject(identity.subject())
                .or(() -> firstLogin(accounts, identity))
                .orElseThrow(() -> new Falha(Motivo.SEM_AUTORIZACAO));
            if (!account.ativa() || (account.bloqueadaAte() != null
                && account.bloqueadaAte().isAfter(OffsetDateTime.now()))) {
                throw new Falha(Motivo.CONTA_INDISPONIVEL);
            }
            if (account.subject() == null) {
                account.vincular(identity.subject());
            }
            return Map.of("token", account.emitirToken());
        });
    }

    private Optional<Conta> firstLogin(ContasBloqueadas accounts, Identidade identity) {
        if (identity.email() == null) {
            return Optional.empty();
        }
        String email = identity.email().toLowerCase(Locale.ROOT);
        if (!email.endsWith("@gmail.com")) {
            return Optional.empty();
        }
        return accounts.unicaPorEmail(email)
            .filter(account -> identity.subject().equals(account.subject())
                || (account.subject() == null && account.primeiroAcessoAutorizado()));
    }

    public void link(Long userId, String credential, String nonce) {
        var identity = verifier.verify(credential, nonce);
        access.emTransacao(accounts -> {
            var account = accounts.porId(userId)
                .orElseThrow(() -> new Falha(Motivo.CONTA_INDISPONIVEL));
            if (!account.email().equalsIgnoreCase(identity.email())) {
                throw new Falha(Motivo.EMAIL_DIFERENTE);
            }
            if (account.subject() == null) {
                account.vincular(identity.subject());
            } else if (!account.subject().equals(identity.subject())) {
                throw new Falha(Motivo.OUTRA_IDENTIDADE);
            }
            return null;
        });
    }
}
