package br.com.obra360.infrastructure.configuration;

import br.com.obra360.application.port.out.AlterarSenhaPort;
import br.com.obra360.application.port.out.AtualizarUsuarioContaPort;
import br.com.obra360.application.usecase.AlterarSenha;
import br.com.obra360.application.usecase.AtualizarUsuarioConta;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
public class ContaConfiguration {
    @Bean
    AlterarSenha alterarSenha(AlterarSenhaPort alterarSenhaPort) {
        return new AlterarSenha(alterarSenhaPort);
    }

    @Bean
    AtualizarUsuarioConta atualizarUsuarioConta(AtualizarUsuarioContaPort atualizarUsuarioContaPort) {
        return new AtualizarUsuarioConta(atualizarUsuarioContaPort);
    }
}
