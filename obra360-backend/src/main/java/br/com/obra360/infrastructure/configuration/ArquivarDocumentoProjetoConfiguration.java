package br.com.obra360.infrastructure.configuration;

import br.com.obra360.application.port.out.ArquivarDocumentoProjetoPort;
import br.com.obra360.application.usecase.ArquivarDocumentoProjeto;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class ArquivarDocumentoProjetoConfiguration {
    @Bean
    ArquivarDocumentoProjeto arquivarDocumentoProjeto(ArquivarDocumentoProjetoPort port) {
        return new ArquivarDocumentoProjeto(port);
    }
}
