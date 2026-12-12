package br.com.obra360.infrastructure.configuration;

import br.com.obra360.application.port.out.AcessoFuncionarioPort;
import br.com.obra360.application.port.out.RhHistoricoPort;
import br.com.obra360.application.service.RhHistoricoService;
import br.com.obra360.application.service.AcessoFuncionarioService;
import br.com.obra360.application.service.LicencaService;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
public class AcessoFuncionarioConfiguration {
    @Bean
    RhHistoricoService rhHistoricoService(RhHistoricoPort port) {
        return new RhHistoricoService(port);
    }

    @Bean
    AcessoFuncionarioService acessoFuncionario(AcessoFuncionarioPort port, LicencaService licencas) {
        return new AcessoFuncionarioService(port, licencas);
    }
}
