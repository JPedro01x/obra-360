package br.com.obra360.infrastructure.configuration;

import br.com.obra360.application.port.out.QualidadeSegurancaPort;
import br.com.obra360.application.usecase.AtualizarStatusOcorrenciaQualidade;
import br.com.obra360.application.usecase.ListarOcorrenciasQualidade;
import br.com.obra360.application.usecase.RegistrarOcorrenciaQualidade;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class QualidadeSegurancaConfiguration {
    @Bean RegistrarOcorrenciaQualidade registrarOcorrenciaQualidade(QualidadeSegurancaPort port) {
        return new RegistrarOcorrenciaQualidade(port);
    }

    @Bean ListarOcorrenciasQualidade listarOcorrenciasQualidade(QualidadeSegurancaPort port) {
        return new ListarOcorrenciasQualidade(port);
    }

    @Bean AtualizarStatusOcorrenciaQualidade atualizarStatusOcorrenciaQualidade(QualidadeSegurancaPort port) {
        return new AtualizarStatusOcorrenciaQualidade(port);
    }
}
