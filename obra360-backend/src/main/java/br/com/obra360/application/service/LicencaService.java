package br.com.obra360.application.service;

import br.com.obra360.application.port.out.LicencaPort;
import br.com.obra360.application.port.out.LicencaPort.Recurso;
import java.util.Map;

public record LicencaService(LicencaPort port) {
    public static final class LimiteAtingido extends RuntimeException {
        public LimiteAtingido(String message) {
            super(message);
        }
    }

    public void user(Long tenant, boolean acceptingReservedInvitation) {
        var consumo = port.bloquearEConsultar(tenant, Recurso.USUARIO);
        if (acceptingReservedInvitation ? consumo.usado() > consumo.limite() : consumo.usado() >= consumo.limite()) {
            throw new LimiteAtingido("Limite de usuários atingido. Convites pendentes reservam vagas; revise os acessos ou solicite ajuste ao operador.");
        }
    }

    public void project(Long tenant) {
        var consumo = port.bloquearEConsultar(tenant, Recurso.OBRA);
        if (consumo.usado() >= consumo.limite()) {
            throw new LimiteAtingido("Limite de obras atingido. Solicite ajuste ao operador.");
        }
    }

    public void model(Long tenant) {
        var consumo = port.bloquearEConsultar(tenant, Recurso.MODELO);
        if (consumo.usado() >= consumo.limite()) {
            throw new LimiteAtingido("Limite de modelos atingido. Solicite ajuste ao operador.");
        }
    }

    public Map<String, Object> usage(Long tenant) {
        var uso = port.consultar(tenant);
        return Map.of("plano", uso.plano(), "cobrancaAutomatica", false, "usuariosAtivos", uso.usuariosAtivos(),
            "convitesPendentes", uso.convitesPendentes(), "projetos", uso.projetos(), "modelos", uso.modelos(),
            "limiteUsuarios", uso.limiteUsuarios(), "limiteProjetos", uso.limiteProjetos(), "limiteModelos", uso.limiteModelos());
    }
}
