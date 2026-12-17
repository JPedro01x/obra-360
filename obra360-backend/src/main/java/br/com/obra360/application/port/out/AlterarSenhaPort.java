package br.com.obra360.application.port.out;

public interface AlterarSenhaPort {
    void alterar(long usuarioId, String senhaAtual, String novaSenha);
}
