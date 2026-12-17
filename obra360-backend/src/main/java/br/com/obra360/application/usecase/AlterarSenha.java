package br.com.obra360.application.usecase;

import br.com.obra360.application.port.out.AlterarSenhaPort;

public class AlterarSenha {
    private final AlterarSenhaPort alterarSenha;

    public AlterarSenha(AlterarSenhaPort alterarSenha) {
        this.alterarSenha = alterarSenha;
    }

    public void executar(long usuarioId, String senhaAtual, String novaSenha) {
        alterarSenha.alterar(usuarioId, senhaAtual, novaSenha);
    }
}
