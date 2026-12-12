package br.com.obra360.application.usecase;

import br.com.obra360.application.port.out.LoginPort;
import java.time.OffsetDateTime;

public record AutenticarUsuario(LoginPort port) {
    public enum Status { AUTENTICADO, CREDENCIAIS_INVALIDAS, IP_BLOQUEADO }
    public record Resultado(Status status, LoginPort.Conta conta, String token) {}

    public Resultado executar(String email, String senha, String perfil, String ip) {
        if (port.ipBloqueado(ip)) return new Resultado(Status.IP_BLOQUEADO, null, null);
        return port.comContaBloqueadaParaAtualizacao(email.trim(), credencial -> {
            var conta = credencial.conta();
            var agora = OffsetDateTime.now();
            boolean bloqueada = conta.bloqueadaAte() != null && conta.bloqueadaAte().isAfter(agora);
            int falhas = conta.falhas();
            if (!bloqueada && conta.bloqueadaAte() != null) {
                credencial.registrarFalhas(0, null);
                falhas = 0;
            }
            if (!bloqueada && conta.ativa() && conta.empresaId() != null && credencial.confereSenha(senha)
                && (perfil == null || perfil.isBlank() || conta.perfil().equals(perfil))) {
                credencial.registrarFalhas(0, null);
                String token = credencial.emitirToken();
                port.registrarSucessoIp(ip);
                return new Resultado(Status.AUTENTICADO, conta, token);
            }
            if (!bloqueada && conta.ativa()) {
                int total = Math.min(5, falhas + 1);
                credencial.registrarFalhas(total, total >= 5 ? agora.plusMinutes(15) : null);
            }
            return falha(ip);
        }).orElseGet(() -> falha(ip));
    }

    private Resultado falha(String ip) {
        port.registrarFalhaIp(ip);
        return new Resultado(Status.CREDENCIAIS_INVALIDAS, null, null);
    }
}
