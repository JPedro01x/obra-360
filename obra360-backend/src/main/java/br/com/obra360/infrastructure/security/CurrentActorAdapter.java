package br.com.obra360.infrastructure.security;

import br.com.obra360.application.model.CurrentActor;
import br.com.obra360.application.port.out.CurrentActorPort;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

@Component
public class CurrentActorAdapter implements CurrentActorPort {
    @Override
    public CurrentActor currentActor() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated() || authentication instanceof AnonymousAuthenticationToken) {
            throw new IllegalStateException("Não há usuário autenticado no contexto atual.");
        }
        long userId;
        try {
            userId = Long.parseLong(authentication.getName());
        } catch (NumberFormatException ex) {
            throw new IllegalStateException("A identidade autenticada não possui um identificador numérico.", ex);
        }
        boolean superAdmin = authentication.getAuthorities().stream()
            .anyMatch(authority -> "ROLE_SUPER_ADMIN".equals(authority.getAuthority()));
        return new CurrentActor(userId, superAdmin);
    }
}
