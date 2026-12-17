package br.com.obra360.infrastructure.security;

import br.com.obra360.application.model.SessaoRenovada;
import br.com.obra360.application.port.out.RenovarSessaoPort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

import java.util.Optional;

@Component
public class RenovarSessaoAdapter implements RenovarSessaoPort {
    private final SessionRefreshService sessions;

    public RenovarSessaoAdapter(SessionRefreshService sessions) {
        this.sessions = sessions;
    }

    @Override
    public Optional<SessaoRenovada> renovar(String refreshToken) {
        try {
            var renewed = sessions.renew(refreshToken);
            return Optional.of(new SessaoRenovada(renewed.accessToken(), renewed.refreshToken()));
        } catch (ResponseStatusException exception) {
            if (exception.getStatusCode().value() == HttpStatus.UNAUTHORIZED.value()) return Optional.empty();
            throw exception;
        }
    }
}
