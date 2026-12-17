package br.com.obra360.application.model;

public record SessaoLogin(String token, String refreshToken, Long userId, Long empresaId,
                          String nome, String email, String perfil) {
    @Override
    public String toString() {
        return "SessaoLogin[token=[REDACTED], refreshToken=[REDACTED], userId=" + userId
            + ", empresaId=" + empresaId + ", nome=" + nome + ", email=" + email + ", perfil=" + perfil + "]";
    }
}
