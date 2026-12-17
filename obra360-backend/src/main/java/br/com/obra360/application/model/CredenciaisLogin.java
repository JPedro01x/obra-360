package br.com.obra360.application.model;

public record CredenciaisLogin(String email, String senha, String perfil, String ipCliente) {
    @Override
    public String toString() {
        return "CredenciaisLogin[email=" + email + ", senha=[REDACTED], perfil=" + perfil + ", ipCliente=" + ipCliente + "]";
    }
}
