package br.com.obra360.infrastructure.security;

import br.com.obra360.application.port.out.CurrentTenantPort;
import org.springframework.stereotype.Component;

@Component
public class CurrentTenantAdapter implements CurrentTenantPort {
    @Override
    public Long currentTenantId() {
        return TenantContext.getCurrentTenant();
    }
}
