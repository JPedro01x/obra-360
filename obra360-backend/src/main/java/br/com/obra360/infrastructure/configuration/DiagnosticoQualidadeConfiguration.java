package br.com.obra360.infrastructure.configuration;

import br.com.obra360.application.port.out.DiagnosticoQualidadePort;
import br.com.obra360.application.usecase.ConsultarDiagnosticoQualidade;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
public class DiagnosticoQualidadeConfiguration {
    @Bean
    ConsultarDiagnosticoQualidade consultarDiagnosticoQualidade(DiagnosticoQualidadePort port) {
        return new ConsultarDiagnosticoQualidade(port);
    }
}
