package br.com.obra360.infrastructure.configuration;

import br.com.obra360.application.port.out.ExportacaoEmpresaPort;
import br.com.obra360.application.usecase.GerenciarExportacaoEmpresa;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
public class GerenciarExportacaoEmpresaConfiguration {
    @Bean
    GerenciarExportacaoEmpresa gerenciarExportacaoEmpresa(ExportacaoEmpresaPort port) {
        return new GerenciarExportacaoEmpresa(port);
    }
}
