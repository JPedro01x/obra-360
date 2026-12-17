package br.com.obra360.infrastructure.persistence.adapter;

import br.com.obra360.application.model.FalhaMensageriaRegistro;
import br.com.obra360.application.model.FalhaMensageriaResumo;
import br.com.obra360.application.model.PaginaFalhasMensageria;
import br.com.obra360.application.model.ResultadoReprocessamentoMensageria;
import br.com.obra360.application.port.out.MensageriaQuarentenaPort;
import br.com.obra360.application.port.out.ProcessarEventoMensageriaPort;
import br.com.obra360.application.port.out.RegistrarAuditoriaOperacionalPort;
import br.com.obra360.domain.entity.EventoMensagemEntity;
import br.com.obra360.domain.entity.FalhaMensageriaEntity;
import br.com.obra360.domain.entity.UsuarioEntity;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import java.time.OffsetDateTime;
import java.util.Objects;

@Repository
public class MensageriaQuarentenaJpaAdapter implements MensageriaQuarentenaPort {
    private final EntityManager entityManager;
    private final ProcessarEventoMensageriaPort consumer;
    private final RegistrarAuditoriaOperacionalPort operations;

    public MensageriaQuarentenaJpaAdapter(EntityManager entityManager, ProcessarEventoMensageriaPort consumer, RegistrarAuditoriaOperacionalPort operations) {
        this.entityManager = entityManager;
        this.consumer = consumer;
        this.operations = operations;
    }

    @Override @Transactional
    public void registrar(FalhaMensageriaRegistro falha) {
        if (entityManager.find(FalhaMensageriaEntity.class, falha.id()) != null) return;
        var entity = new FalhaMensageriaEntity();
        entity.setId(falha.id()); entity.setTopico(falha.topico()); entity.setParticao(falha.particao());
        entity.setDeslocamento(falha.deslocamento()); entity.setHashConteudo(falha.hashConteudo());
        entity.setTipoErro(falha.tipoErro()); entity.setCriadoEm(falha.criadoEm());
        if (falha.eventoId() != null) {
            var event = entityManager.find(EventoMensagemEntity.class, falha.eventoId(), LockModeType.PESSIMISTIC_WRITE);
            if (event != null) { entity.setEventoId(event.getId()); entity.setEmpresaId(event.getEmpresaId()); }
        }
        entityManager.persist(entity); entityManager.flush();
        org.slf4j.LoggerFactory.getLogger(getClass()).warn("Evento Kafka colocado em quarentena: {}.", falha.id());
    }

    @Override @Transactional(readOnly = true)
    public PaginaFalhasMensageria listar(long empresaId, int page, int size) {
        var items = entityManager.createQuery("select f from FalhaMensageriaEntity f where f.empresaId=:empresa order by f.criadoEm desc,f.id desc",
                FalhaMensageriaEntity.class).setParameter("empresa", empresaId).setFirstResult(page * size).setMaxResults(size).getResultList()
            .stream().map(MensageriaQuarentenaJpaAdapter::toResumo).toList();
        long total = entityManager.createQuery("select count(f) from FalhaMensageriaEntity f where f.empresaId=:empresa", Long.class)
            .setParameter("empresa", empresaId).getSingleResult();
        return new PaginaFalhasMensageria(items, total, page, size);
    }

    @Override @Transactional
    public ResultadoReprocessamentoMensageria reprocessar(long empresaId, String falhaId, long operadorId) {
        var failure = entityManager.find(FalhaMensageriaEntity.class, falhaId, LockModeType.PESSIMISTIC_WRITE);
        if (failure == null || !Objects.equals(failure.getEmpresaId(), empresaId))
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        if (failure.getResolvidoEm() != null) return new ResultadoReprocessamentoMensageria(true);
        var event = failure.getEventoId() == null ? null : entityManager.find(EventoMensagemEntity.class, failure.getEventoId());
        if (event == null || !Objects.equals(failure.getEmpresaId(), event.getEmpresaId()))
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Evento original indisponível para reprocessamento.");
        var user = entityManager.find(UsuarioEntity.class, operadorId);
        if (user == null || !Objects.equals(failure.getEmpresaId(), user.getEmpresaId()))
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        consumer.processar(event.getId());
        failure.setResolvidoEm(OffsetDateTime.now()); failure.setOperadorId(operadorId);
        operations.registrar("REPROCESSAR_MENSAGERIA", "falha_mensageria", event.getOrdemId(), operadorId);
        return new ResultadoReprocessamentoMensageria(true);
    }

    private static FalhaMensageriaResumo toResumo(FalhaMensageriaEntity f) {
        return new FalhaMensageriaResumo(f.getId(), f.getEmpresaId(), f.getEventoId(), f.getTopico(), f.getParticao(),
            f.getDeslocamento(), f.getHashConteudo(), f.getTipoErro(), f.getCriadoEm(), f.getResolvidoEm(), f.getOperadorId());
    }
}
