package br.com.obra360.infrastructure.configuration;

import br.com.obra360.application.port.out.DocumentosProjetoPort;
import br.com.obra360.application.usecase.CadastrarDocumentoProjeto;
import br.com.obra360.application.usecase.ListarDocumentosProjeto;
import br.com.obra360.application.usecase.ListarDocumentosProjetoPorObra;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
public class DocumentosProjetoConfiguration {
    @Bean ListarDocumentosProjeto listarDocumentosProjeto(DocumentosProjetoPort port) { return new ListarDocumentosProjeto(port); }
    @Bean ListarDocumentosProjetoPorObra listarDocumentosProjetoPorObra(DocumentosProjetoPort port) { return new ListarDocumentosProjetoPorObra(port); }
    @Bean CadastrarDocumentoProjeto cadastrarDocumentoProjeto(DocumentosProjetoPort port) { return new CadastrarDocumentoProjeto(port); }
}
