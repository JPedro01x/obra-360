package br.com.obra360.application.model;

public record ResultadoLogin(Status status, SessaoLogin sessao) {
    public enum Status { AUTENTICADO, CREDENCIAIS_INVALIDAS, IP_BLOQUEADO }

    public static ResultadoLogin autenticado(SessaoLogin sessao) {
        return new ResultadoLogin(Status.AUTENTICADO, sessao);
    }

    public static ResultadoLogin falha() {
        return new ResultadoLogin(Status.CREDENCIAIS_INVALIDAS, null);
    }

    public static ResultadoLogin ipBloqueado() {
        return new ResultadoLogin(Status.IP_BLOQUEADO, null);
    }
}
