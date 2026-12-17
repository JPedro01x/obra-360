package br.com.obra360.infrastructure.configuration;

import br.com.obra360.application.port.out.CurrentTenantPort;
import br.com.obra360.application.port.out.PrivacidadePort;
import br.com.obra360.application.usecase.ConsultarInformacoesPrivacidade;
import br.com.obra360.application.usecase.ConsultarPreferenciasPrivacidade;
import br.com.obra360.application.usecase.SalvarPreferenciasPrivacidade;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
public class PrivacidadeConfiguration {
    @Bean ConsultarInformacoesPrivacidade consultarInformacoesPrivacidade(
            @Value("${obra360.privacidade.email:}") String email,
            @Value("${obra360.privacidade.empresa:}") String empresa,
            @Value("${obra360.privacidade.cnpj:}") String cnpj,
            @Value("${obra360.privacidade.endereco:}") String endereco) {
        return new ConsultarInformacoesPrivacidade(email, empresa, cnpj, endereco);
    }
    @Bean ConsultarPreferenciasPrivacidade consultarPreferenciasPrivacidade(PrivacidadePort port) {
        return new ConsultarPreferenciasPrivacidade(port);
    }
    @Bean SalvarPreferenciasPrivacidade salvarPreferenciasPrivacidade(PrivacidadePort port, CurrentTenantPort tenant) {
        return new SalvarPreferenciasPrivacidade(port, tenant);
    }
}
