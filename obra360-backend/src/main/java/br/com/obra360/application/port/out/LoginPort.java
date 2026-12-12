package br.com.obra360.application.port.out;

import java.time.OffsetDateTime;
import java.util.Optional;
import java.util.function.Function;

public interface LoginPort {
    record Conta(Long id, Long empresaId, String nome, String email, String perfil,
        boolean ativa, int falhas, OffsetDateTime bloqueadaAte) {}

    interface Credencial {
        Conta conta();
        boolean confereSenha(String senha);
        void registrarFalhas(int falhas, OffsetDateTime bloqueadaAte);
        String emitirToken();
    }

    <T> Optional<T> comContaBloqueadaParaAtualizacao(String email, Function<Credencial, T> acao);
    boolean ipBloqueado(String ip);
    void registrarFalhaIp(String ip);
    void registrarSucessoIp(String ip);
}
