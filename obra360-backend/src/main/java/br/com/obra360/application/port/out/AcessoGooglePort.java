package br.com.obra360.application.port.out;

import java.time.OffsetDateTime;
import java.util.Optional;
import java.util.function.Function;

public interface AcessoGooglePort {
    interface Conta {
        String email();
        String subject();
        boolean ativa();
        boolean primeiroAcessoAutorizado();
        OffsetDateTime bloqueadaAte();
        void vincular(String subject);
        String emitirToken();
    }

    interface ContasBloqueadas {
        Optional<Conta> porSubject(String subject);
        Optional<Conta> unicaPorEmail(String email);
        Optional<Conta> porId(Long id);
    }

    <T> T emTransacao(Function<ContasBloqueadas, T> operacao);
}
