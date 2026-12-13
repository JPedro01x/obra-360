package br.com.obra360.infrastructure.persistence;

import br.com.obra360.application.exception.MedicaoFisicaException;
import br.com.obra360.application.port.out.DocumentStoragePort;
import br.com.obra360.application.port.out.GerenciarMedicoesFisicasPort;
import br.com.obra360.application.service.OperacaoService;
import br.com.obra360.domain.entity.*;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import java.io.IOException;
import java.util.List;

@Repository
@RequiredArgsConstructor
public class MedicaoFisicaJpaAdapter implements GerenciarMedicoesFisicasPort {
    private final EntityManager em;
    private final DocumentStoragePort storage;
    private final OperacaoService operations;

    @Override @Transactional
    public List<Evento> historico(long empresaId, long medicaoId) {
        own(empresaId, medicaoId, null);
        @SuppressWarnings("unchecked") List<Object[]> rows = em.createNativeQuery("select e.id,e.usuario_id,u.nome,e.acao,e.status_anterior,e.status_novo,e.criado_em from medicao_fisica_evento e join usuario u on u.id=e.usuario_id and u.empresa_id=e.empresa_id where e.empresa_id=:t and e.medicao_id=:m order by e.criado_em,e.id")
                .setParameter("t", empresaId).setParameter("m", medicaoId).getResultList();
        return rows.stream().map(r -> new Evento(((Number)r[0]).longValue(), ((Number)r[1]).longValue(), String.valueOf(r[2]),
                String.valueOf(r[3]), r[4] == null ? null : String.valueOf(r[4]), String.valueOf(r[5]), String.valueOf(r[6]))).toList();
    }

    @Override @Transactional
    public List<Anexo> anexos(long empresaId, long medicaoId) {
        own(empresaId, medicaoId, null);
        return em.createQuery("select a from MedicaoFisicaAnexoEntity a where a.empresaId=:t and a.medicaoId=:m order by a.criadoEm,a.id", MedicaoFisicaAnexoEntity.class)
                .setParameter("t", empresaId).setParameter("m", medicaoId).getResultList().stream().map(MedicaoFisicaJpaAdapter::anexo).toList();
    }

    @Override @Transactional
    public Anexo anexar(long empresaId, long usuarioId, long medicaoId, String nome, String mime, byte[] conteudo, String sha256) {
        var measurement = own(empresaId, medicaoId, LockModeType.PESSIMISTIC_WRITE);
        if (!"EM_MEDICAO".equals(measurement.getStatus())) throw conflict("Anexe evidências antes da aprovação da medição.");
        long count = em.createQuery("select count(a) from MedicaoFisicaAnexoEntity a where a.empresaId=:t and a.medicaoId=:m", Long.class)
                .setParameter("t", empresaId).setParameter("m", medicaoId).getSingleResult();
        if (count >= 20) throw conflict("Limite de 20 anexos por medição.");
        String key;
        try { key = storage.put(conteudo); }
        catch (IOException e) { throw unavailable("Não foi possível armazenar o anexo."); }
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override public void afterCompletion(int status) { if (status != STATUS_COMMITTED) try { storage.delete(key); } catch (Exception ignored) { } }
        });
        var attachment = MedicaoFisicaAnexoEntity.builder().empresaId(empresaId).medicaoId(medicaoId).usuarioId(usuarioId)
                .nomeArquivo(nome).arquivoKey(key).sha256(sha256).mime(mime).tamanho((long)conteudo.length).build();
        em.persist(attachment); em.flush(); operations.audit("ANEXAR_EVIDENCIA_MEDICAO", "medicao_fisica_anexo", attachment.getId(), usuarioId);
        return anexo(attachment);
    }

    @Override @Transactional
    public Arquivo baixarAnexo(long empresaId, long medicaoId, long anexoId) {
        own(empresaId, medicaoId, null);
        var attachment = em.createQuery("select a from MedicaoFisicaAnexoEntity a where a.id=:a and a.empresaId=:t and a.medicaoId=:m", MedicaoFisicaAnexoEntity.class)
                .setParameter("a", anexoId).setParameter("t", empresaId).setParameter("m", medicaoId).getResultStream().findFirst()
                .orElseThrow(() -> missing("Anexo não encontrado nesta empresa."));
        try { return new Arquivo(attachment.getNomeArquivo(), attachment.getMime(), attachment.getSha256(), storage.read(attachment.getArquivoKey())); }
        catch (IOException e) { throw unavailable("Anexo indisponível no armazenamento."); }
    }

    @Override @Transactional
    public Medicao criar(long empresaId, long usuarioId, NovaMedicao command) {
        projeto(empresaId, command.projetoId());
        var stage = stage(command.etapaId(), command.projetoId(), true);
        Long duplicates = em.createQuery("select count(m) from MedicaoFisicaEntity m where m.empresaId=:t and m.etapaCronogramaId=:e and m.competencia=:c", Long.class)
                .setParameter("t", empresaId).setParameter("e", command.etapaId()).setParameter("c", command.competencia()).getSingleResult();
        if (duplicates > 0) throw conflict("Já existe medição desta etapa para a competência informada.");
        if (command.percentualMedido().compareTo(stage.getPercentualExecutado()) < 0)
            throw conflict("O avanço medido não pode ser menor que o avanço registrado na etapa.");
        var entity = MedicaoFisicaEntity.builder().empresaId(empresaId).projetoObraId(command.projetoId()).etapaCronogramaId(command.etapaId())
                .competencia(command.competencia()).descricao(command.descricao().trim()).quantidade(command.quantidade()).unidade(command.unidade().trim())
                .percentualAnterior(stage.getPercentualExecutado()).percentualMedido(command.percentualMedido()).valorMedido(command.valorMedido())
                .status("EM_MEDICAO").criadoPor(usuarioId).build();
        em.persist(entity); em.flush(); event(entity, "CRIADA", null, entity.getStatus(), usuarioId);
        operations.audit("CRIAR_MEDICAO_FISICA", "medicao_fisica", entity.getId(), usuarioId);
        return medicao(entity);
    }

    @Override @Transactional
    public Medicao atualizar(long empresaId, long usuarioId, long id, EdicaoMedicao command) {
        var entity = own(empresaId, id, LockModeType.PESSIMISTIC_WRITE);
        if (!"EM_MEDICAO".equals(entity.getStatus())) throw conflict("Somente medições em análise podem ser editadas.");
        var stage = stage(entity.getEtapaCronogramaId(), entity.getProjetoObraId(), true);
        if (command.percentualMedido().compareTo(stage.getPercentualExecutado()) < 0) throw conflict("O percentual já executado na etapa não pode ser reduzido.");
        entity.setDescricao(command.descricao().trim()); entity.setQuantidade(command.quantidade()); entity.setUnidade(command.unidade().trim());
        entity.setPercentualMedido(command.percentualMedido()); entity.setValorMedido(command.valorMedido());
        event(entity, "EDITADA", "EM_MEDICAO", "EM_MEDICAO", usuarioId); operations.audit("ATUALIZAR_MEDICAO_FISICA", "medicao_fisica", id, usuarioId);
        return medicao(entity);
    }

    @Override @Transactional
    public Medicao aprovar(long empresaId, long usuarioId, long id) {
        var entity = own(empresaId, id, LockModeType.PESSIMISTIC_WRITE); requireStatus(entity, "EM_MEDICAO");
        var stage = stage(entity.getEtapaCronogramaId(), entity.getProjetoObraId(), true);
        if (stage.getPercentualExecutado().compareTo(entity.getPercentualAnterior()) != 0)
            throw conflict("O avanço da etapa mudou desde esta medição. Atualize o percentual antes de aprovar.");
        stage.setPercentualExecutado(entity.getPercentualMedido()); entity.setStatus("APROVADO_ENGENHEIRO"); entity.setAprovadoPor(usuarioId);
        event(entity, "APROVADA", "EM_MEDICAO", entity.getStatus(), usuarioId); operations.audit("APROVAR_MEDICAO_FISICA", "medicao_fisica", id, usuarioId);
        return medicao(entity);
    }

    @Override @Transactional
    public Medicao liberar(long empresaId, long usuarioId, long id) {
        var entity = own(empresaId, id, LockModeType.PESSIMISTIC_WRITE); requireStatus(entity, "APROVADO_ENGENHEIRO");
        entity.setStatus("LIBERADO_FINANCEIRO"); entity.setLiberadoPor(usuarioId);
        event(entity, "LIBERADA_FINANCEIRO", "APROVADO_ENGENHEIRO", entity.getStatus(), usuarioId);
        operations.audit("LIBERAR_MEDICAO_FINANCEIRA", "medicao_fisica", id, usuarioId);
        return medicao(entity);
    }

    private ProjetoObraEntity projeto(long empresaId, long id) {
        return em.createQuery("select p from ProjetoObraEntity p where p.id=:id and p.empresaId=:t", ProjetoObraEntity.class)
                .setParameter("id", id).setParameter("t", empresaId).getResultStream().findFirst().orElseThrow(() -> missing("Projeto não encontrado nesta empresa."));
    }
    private MedicaoFisicaEntity own(long empresaId, long id, LockModeType lock) {
        var query = em.createQuery("select m from MedicaoFisicaEntity m where m.id=:id and m.empresaId=:t", MedicaoFisicaEntity.class).setParameter("id", id).setParameter("t", empresaId);
        if (lock != null) query.setLockMode(lock);
        return query.getResultStream().findFirst().orElseThrow(() -> missing("Medição não encontrada nesta empresa."));
    }
    private EtapaCronogramaEntity stage(Long id, Long project, boolean lock) {
        var query = em.createQuery("select e from EtapaCronogramaEntity e where e.id=:id and e.projetoObraId=:p", EtapaCronogramaEntity.class).setParameter("id", id).setParameter("p", project);
        if (lock) query.setLockMode(LockModeType.PESSIMISTIC_WRITE);
        return query.getResultStream().findFirst().orElseThrow(() -> missing("Etapa do cronograma não encontrada neste projeto."));
    }
    private void requireStatus(MedicaoFisicaEntity entity, String status) { if (!status.equals(entity.getStatus())) throw conflict("A medição mudou de situação. Atualize a consulta."); }
    private void event(MedicaoFisicaEntity entity, String action, String before, String after, long actor) {
        em.createNativeQuery("insert into medicao_fisica_evento (empresa_id,medicao_id,usuario_id,acao,status_anterior,status_novo) values (:t,:m,:u,:a,:b,:d)")
                .setParameter("t", entity.getEmpresaId()).setParameter("m", entity.getId()).setParameter("u", actor).setParameter("a", action)
                .setParameter("b", before).setParameter("d", after).executeUpdate();
    }
    private static Medicao medicao(MedicaoFisicaEntity m) { return new Medicao(m.getId(),m.getEmpresaId(),m.getProjetoObraId(),m.getEtapaCronogramaId(),m.getCompetencia(),m.getDescricao(),m.getQuantidade(),m.getUnidade(),m.getPercentualAnterior(),m.getPercentualMedido(),m.getValorMedido(),m.getStatus(),m.getCriadoPor(),m.getAprovadoPor(),m.getLiberadoPor(),m.getCriadoEm(),m.getAtualizadoEm()); }
    private static Anexo anexo(MedicaoFisicaAnexoEntity a) { return new Anexo(a.getId(),a.getNomeArquivo(),a.getMime(),a.getTamanho(),a.getSha256(),a.getUsuarioId(),String.valueOf(a.getCriadoEm())); }
    private static MedicaoFisicaException missing(String message) { return new MedicaoFisicaException(MedicaoFisicaException.Codigo.NAO_ENCONTRADO,message); }
    private static MedicaoFisicaException conflict(String message) { return new MedicaoFisicaException(MedicaoFisicaException.Codigo.CONFLITO,message); }
    private static MedicaoFisicaException unavailable(String message) { return new MedicaoFisicaException(MedicaoFisicaException.Codigo.INDISPONIVEL,message); }
}
