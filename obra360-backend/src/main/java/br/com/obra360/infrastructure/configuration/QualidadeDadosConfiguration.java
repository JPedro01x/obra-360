package br.com.obra360.infrastructure.configuration;

import br.com.obra360.application.port.out.QualidadeDadosReadPort;
import br.com.obra360.application.usecase.DiagnosticarQualidadeDados;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
public class QualidadeDadosConfiguration {
    @Bean
    DiagnosticarQualidadeDados diagnosticarQualidadeDados(QualidadeDadosReadPort port) {
        return new DiagnosticarQualidadeDados(port);
    }
}
