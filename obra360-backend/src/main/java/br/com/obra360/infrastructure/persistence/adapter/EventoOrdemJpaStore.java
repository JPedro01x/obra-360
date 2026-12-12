package br.com.obra360.infrastructure.persistence.adapter;

import br.com.obra360.application.port.out.EventoOrdemStore;
import br.com.obra360.application.service.NotificacaoService;
import br.com.obra360.domain.entity.EventoMensagemEntity;
import br.com.obra360.domain.entity.UsuarioEntity;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import java.time.OffsetDateTime;
import java.util.function.Consumer;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Repository
@RequiredArgsConstructor
public class EventoOrdemJpaStore implements EventoOrdemStore {
    private final EntityManager em;
    private final NotificacaoService notifications;

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public void registrar(Evento evento) {
        var record = new EventoMensagemEntity();
        record.setId(evento.id());
        record.setEmpresaId(evento.empresaId());
        record.setUsuarioId(evento.destinatarioId());
        record.setOrdemId(evento.ordemId());
        record.setProtocolo(evento.protocolo());
        record.setCriadoEm(evento.criadoEm());
        record.setProximaTentativa(evento.criadoEm());
        em.persist(record);
    }

    @Override
    @Transactional
    public void processarSePendente(String id, Consumer<Entrega> acao) {
        var row = em.find(EventoMensagemEntity.class, id, LockModeType.PESSIMISTIC_WRITE);
        if (row == null || row.getProcessadoEm() != null) return;
        acao.accept(new Entrega() {
            @Override
            public Evento evento() {
                return new Evento(row.getId(), row.getEmpresaId(), row.getUsuarioId(), row.getOrdemId(),
                    row.getProtocolo(), row.getCriadoEm());
            }

            @Override
            public boolean destinatarioAtivoNaEmpresa() {
                var user = em.find(UsuarioEntity.class, row.getUsuarioId());
                return user != null && row.getEmpresaId().equals(user.getEmpresaId())
                    && Boolean.TRUE.equals(user.getAtivo());
            }

            @Override
            public void notificar(String chave, String mensagem) {
                notifications.sendOnceForCompany(row.getEmpresaId(), row.getUsuarioId(), chave, mensagem);
            }

            @Override
            public void registrarProcessamento(OffsetDateTime instante) {
                row.setProcessadoEm(instante);
            }
        });
    }
}
