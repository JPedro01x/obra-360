package br.com.obra360.infrastructure.configuration;

import br.com.obra360.application.port.out.ListarDocumentosRhPort;
import br.com.obra360.application.usecase.ListarDocumentosRh;
import br.com.obra360.application.port.out.AtualizarStatusDocumentoRhPort;
import br.com.obra360.application.usecase.AtualizarStatusDocumentoRh;
import br.com.obra360.application.port.out.ConsultarHistoricoRhPort;
import br.com.obra360.application.usecase.ConsultarHistoricoRh;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class DocumentosRhConfiguration {
    @Bean
    ListarDocumentosRh listarDocumentosRh(ListarDocumentosRhPort documents) {
        return new ListarDocumentosRh(documents);
    }

    @Bean
    AtualizarStatusDocumentoRh atualizarStatusDocumentoRh(AtualizarStatusDocumentoRhPort documents) {
        return new AtualizarStatusDocumentoRh(documents);
    }

    @Bean
    ConsultarHistoricoRh consultarHistoricoRh(ConsultarHistoricoRhPort historico) {
        return new ConsultarHistoricoRh(historico);
    }
}
