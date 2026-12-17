package br.com.obra360.infrastructure.configuration;

import br.com.obra360.application.port.out.EnviarDocumentoProjetoPort;
import br.com.obra360.application.usecase.EnviarDocumentoProjeto;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class EnviarDocumentoProjetoConfiguration {
    @Bean
    EnviarDocumentoProjeto enviarDocumentoProjeto(EnviarDocumentoProjetoPort port) {
        return new EnviarDocumentoProjeto(port);
    }
}
