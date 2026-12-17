package br.com.obra360.application.model;

public record SessaoRenovada(String accessToken, String refreshToken) {
    @Override
    public String toString() {
        return "SessaoRenovada[accessToken=[REDACTED], refreshToken=[REDACTED]]";
    }
}
