package br.com.obra360.infrastructure.configuration;

import br.com.obra360.application.port.out.ProjetosObraPort;
import br.com.obra360.application.usecase.BuscarProjetoObra;
import br.com.obra360.application.usecase.CadastrarProjetoObra;
import br.com.obra360.application.usecase.ListarProjetosObra;
import br.com.obra360.application.usecase.ListarProjetosObraPorEmpresa;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
public class ProjetosObraConfiguration {
    @Bean ListarProjetosObra listarProjetosObra(ProjetosObraPort port) { return new ListarProjetosObra(port); }
    @Bean ListarProjetosObraPorEmpresa listarProjetosObraPorEmpresa(ProjetosObraPort port) { return new ListarProjetosObraPorEmpresa(port); }
    @Bean BuscarProjetoObra buscarProjetoObra(ProjetosObraPort port) { return new BuscarProjetoObra(port); }
    @Bean CadastrarProjetoObra cadastrarProjetoObra(ProjetosObraPort port) { return new CadastrarProjetoObra(port); }
}
