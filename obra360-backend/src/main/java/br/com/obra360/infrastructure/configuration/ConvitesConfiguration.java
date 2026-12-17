package br.com.obra360.infrastructure.configuration;

import br.com.obra360.application.port.out.ConvitesReadPort;
import br.com.obra360.application.usecase.ListarConvites;
import br.com.obra360.application.port.out.ConvitesMutationPort;
import br.com.obra360.application.usecase.AceitarConvite;
import br.com.obra360.application.usecase.CriarConvite;
import br.com.obra360.application.usecase.RevogarConvite;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import java.time.Clock;

@Configuration(proxyBeanMethods = false)
public class ConvitesConfiguration {
    @Bean ListarConvites listarConvites(ConvitesReadPort convites) { return new ListarConvites(convites); }
    @Bean CriarConvite criarConvite(ConvitesMutationPort convites, Clock clock) { return new CriarConvite(convites, clock); }
    @Bean RevogarConvite revogarConvite(ConvitesMutationPort convites) { return new RevogarConvite(convites); }
    @Bean AceitarConvite aceitarConvite(ConvitesMutationPort convites) { return new AceitarConvite(convites); }
}
