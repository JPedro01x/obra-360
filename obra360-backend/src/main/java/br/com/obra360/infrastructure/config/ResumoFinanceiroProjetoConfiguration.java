package br.com.obra360.infrastructure.config;

import br.com.obra360.application.port.out.ConsultarResumoFinanceiroProjetoPort;
import br.com.obra360.application.port.out.CurrentTenantPort;
import br.com.obra360.application.usecase.ConsultarResumoFinanceiroProjeto;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class ResumoFinanceiroProjetoConfiguration {
    @Bean
    ConsultarResumoFinanceiroProjeto consultarResumoFinanceiroProjeto(
        ConsultarResumoFinanceiroProjetoPort resumo, CurrentTenantPort tenant) {
        return new ConsultarResumoFinanceiroProjeto(resumo, tenant);
    }
}
