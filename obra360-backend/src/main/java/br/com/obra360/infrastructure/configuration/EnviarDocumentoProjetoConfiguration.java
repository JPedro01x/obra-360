package br.com.obra360.infrastructure.configuration;

import br.com.obra360.application.port.out.EnviarDocumentoProjetoPort;
import br.com.obra360.application.port.out.DocumentStoragePort;
import br.com.obra360.application.port.out.DocumentoCatalogoPort;
import br.com.obra360.application.usecase.DocumentoCatalogo;
import br.com.obra360.application.port.out.DocumentoOperacionalPort;
import br.com.obra360.application.usecase.ArquivarDocumentoProjeto;
import br.com.obra360.application.usecase.BaixarDocumentoProjeto;
import br.com.obra360.application.usecase.EnviarDocumentoProjeto;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class EnviarDocumentoProjetoConfiguration {
    @Bean
    DocumentoCatalogo documentoCatalogo(DocumentoCatalogoPort port) {
        return new DocumentoCatalogo(port);
    }

    @Bean
    ArquivarDocumentoProjeto arquivarDocumentoProjeto(DocumentoOperacionalPort port) {
        return new ArquivarDocumentoProjeto(port);
    }

    @Bean
    BaixarDocumentoProjeto baixarDocumentoProjeto(DocumentoOperacionalPort port, DocumentStoragePort storage) {
        return new BaixarDocumentoProjeto(port, storage);
    }

    @Bean
    EnviarDocumentoProjeto enviarDocumentoProjeto(EnviarDocumentoProjetoPort port) {
        return new EnviarDocumentoProjeto(port);
    }
}
