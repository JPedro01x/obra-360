package br.com.obra360.infrastructure.configuration;

import br.com.obra360.application.port.out.LicencaPort;
import br.com.obra360.application.service.LicencaService;

import br.com.obra360.application.port.out.EmpresaCadastroPort;
import br.com.obra360.application.port.out.ProvisionamentoPort;
import br.com.obra360.application.service.ProvisionamentoService;
import br.com.obra360.application.usecase.ConsultarECadastrarEmpresas;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class EmpresaCadastroConfiguration {
    @Bean
    LicencaService licencaService(LicencaPort port) {
        return new LicencaService(port);
    }

    @Bean
    ProvisionamentoService provisionamento(ProvisionamentoPort port) {
        return new ProvisionamentoService(port);
    }

    @Bean
    ConsultarECadastrarEmpresas consultarECadastrarEmpresas(EmpresaCadastroPort empresas) {
        return new ConsultarECadastrarEmpresas(empresas);
    }
}
