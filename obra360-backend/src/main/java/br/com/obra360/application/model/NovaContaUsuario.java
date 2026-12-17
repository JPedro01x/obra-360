package br.com.obra360.application.model;

public record NovaContaUsuario(String nome, String email, String senhaInicial, String perfil, Boolean ativo) {
    @Override
    public String toString() {
        return "NovaContaUsuario[nome=" + nome + ", email=" + email + ", senhaInicial=[REDACTED], perfil="
            + perfil + ", ativo=" + ativo + "]";
    }
}
