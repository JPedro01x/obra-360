package br.com.obra360.infrastructure.configuration;

import br.com.obra360.application.port.out.CurrentTenantPort;
import br.com.obra360.application.port.out.PreparacaoTrabalhistaPort;
import br.com.obra360.application.usecase.ConsultarPreparacaoTrabalhista;
import br.com.obra360.application.usecase.ExportarFolhaParaContabilidade;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
public class PreparacaoTrabalhistaConfiguration {
    @Bean ConsultarPreparacaoTrabalhista consultarPreparacaoTrabalhista(PreparacaoTrabalhistaPort port, CurrentTenantPort tenant) {
        return new ConsultarPreparacaoTrabalhista(port, tenant);
    }
    @Bean ExportarFolhaParaContabilidade exportarFolhaParaContabilidade(PreparacaoTrabalhistaPort port, CurrentTenantPort tenant) {
        return new ExportarFolhaParaContabilidade(port, tenant);
    }
}
