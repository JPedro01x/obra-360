package br.com.obra360.application.port.out;

import java.util.function.Function;

public interface AcessoFuncionarioPort {
    record Conta(Long id, Long empresaId, String perfil, boolean ativa) {}

    interface Transacao {
        Conta bloquearConta(Long id);
        boolean vinculoMantido(Long funcionarioId, Long usuarioId);
        boolean vinculadoAOutroFuncionario(Long funcionarioId, Long usuarioId);
        String perfilDoAutor(Long autorId);
        boolean emailOcupado(String email);
        Conta criarColaborador(Long empresaId, String nome, String email, String senhaInicial, String perfil, Long autorId);
        Conta alterarPerfil(Long usuarioId, String perfil, Long autorId);
        void desativar(Long id, Long autorId);
    }

    <T> T emTransacao(Function<Transacao, T> acao);
}
