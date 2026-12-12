package br.com.obra360.infrastructure.configuration;

import br.com.obra360.application.port.out.LoginPort;
import br.com.obra360.application.port.out.AcessoGooglePort;
import br.com.obra360.application.port.out.VerificarIdentidadeGooglePort;
import br.com.obra360.application.service.GoogleIdentityService;
import br.com.obra360.application.port.out.PasswordRecoveryPort;
import br.com.obra360.application.service.PasswordRecoveryService;
import br.com.obra360.application.port.out.CadastroUsuarioPort;
import br.com.obra360.application.usecase.AutenticarUsuario;
import br.com.obra360.application.usecase.CadastrarUsuario;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class LoginConfiguration {
    @Bean
    GoogleIdentityService googleIdentityService(VerificarIdentidadeGooglePort verifier, AcessoGooglePort access) {
        return new GoogleIdentityService(verifier, access);
    }

    @Bean
    PasswordRecoveryService passwordRecoveryService(PasswordRecoveryPort port) {
        return new PasswordRecoveryService(port);
    }

    @Bean
    CadastrarUsuario cadastrarUsuario(CadastroUsuarioPort port) {
        return new CadastrarUsuario(port);
    }

    @Bean
    AutenticarUsuario autenticarUsuario(LoginPort port) {
        return new AutenticarUsuario(port);
    }
}
