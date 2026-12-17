package br.com.obra360.infrastructure.configuration;

import br.com.obra360.application.port.out.BaixarDocumentoProjetoPort;
import br.com.obra360.application.usecase.BaixarDocumentoProjeto;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class BaixarDocumentoProjetoConfiguration {
    @Bean
    BaixarDocumentoProjeto baixarDocumentoProjeto(BaixarDocumentoProjetoPort port) {
        return new BaixarDocumentoProjeto(port);
    }
}
