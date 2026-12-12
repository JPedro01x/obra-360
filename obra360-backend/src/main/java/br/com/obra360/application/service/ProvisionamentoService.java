package br.com.obra360.application.service;

import br.com.obra360.application.port.out.ProvisionamentoPort;
import br.com.obra360.application.port.out.ProvisionamentoPort.Limites;
import br.com.obra360.application.port.out.ProvisionamentoPort.NovaEmpresa;
import java.nio.charset.StandardCharsets;
import java.util.Locale;

/** Operator-only provisioning and licensing rules. */
public class ProvisionamentoService {
    private final ProvisionamentoPort port;

    public ProvisionamentoService(ProvisionamentoPort port) {
        this.port = port;
    }

    public Long create(String name, String legal, String cnpj, String admin, String email, String password,
        String environment, int users, int projects, int models) {
        validarCampo(name, 150);
        validarCampo(legal, 150);
        validarCampo(admin, 100);
        if (cnpj == null || !cnpj.matches("[A-Za-z0-9]{14}")
            || email == null || email.length() > 120 || !email.matches("[^\\s@]+@[^\\s@]+\\.[^\\s@]+")
            || password == null || password.length() < 12 || password.getBytes(StandardCharsets.UTF_8).length > 72
            || !("OPERACAO".equals(environment) || "HOMOLOGACAO".equals(environment))) {
            throw new IllegalArgumentException("Dados de provisionamento inválidos. Confira o arquivo de operação.");
        }
        var limites = validarLimites(users, projects, models);
        return port.criar(new NovaEmpresa(name.trim(), legal.trim(), cnpj.toUpperCase(Locale.ROOT), environment,
            admin.trim(), email.trim().toLowerCase(Locale.ROOT), password, limites));
    }

    public void license(Long tenant, int users, int projects, int models, String plan) {
        var limites = validarLimites(users, projects, models);
        validarCampo(plan, 40);
        port.ajustarLicenca(tenant, limites, plan.trim());
    }

    private Limites validarLimites(int usuarios, int projetos, int modelos) {
        if (usuarios < 1 || usuarios > 100000 || projetos < 1 || projetos > 100000
            || modelos < 1 || modelos > 1000000) {
            throw new IllegalArgumentException("Limites fora do intervalo permitido.");
        }
        return new Limites(usuarios, projetos, modelos);
    }

    private void validarCampo(String value, int max) {
        if (value == null || value.isBlank() || value.length() > max) {
            throw new IllegalArgumentException("Campo obrigatório ausente ou excedido.");
        }
    }
}
