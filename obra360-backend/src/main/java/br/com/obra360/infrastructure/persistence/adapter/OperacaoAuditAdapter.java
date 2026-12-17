package br.com.obra360.infrastructure.persistence.adapter;

import br.com.obra360.application.port.out.RegistrarAuditoriaOperacionalPort;
import br.com.obra360.application.service.OperacaoService;
import org.springframework.stereotype.Component;

@Component
public class OperacaoAuditAdapter implements RegistrarAuditoriaOperacionalPort {
    private final OperacaoService operations;
    public OperacaoAuditAdapter(OperacaoService operations) { this.operations = operations; }
    @Override public void registrar(String acao, String recurso, Long recursoId, Long atorId) {
        operations.audit(acao, recurso, recursoId, atorId);
    }
}
