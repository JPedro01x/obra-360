package br.com.obra360.infrastructure.persistence.adapter;

import br.com.obra360.application.port.out.DocumentStoragePort;
import br.com.obra360.application.port.out.RhDossiePort;
import br.com.obra360.application.service.OperacaoService;
import br.com.obra360.domain.entity.*;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.server.ResponseStatusException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.*;

@Repository
@RequiredArgsConstructor
public class RhDossieJpaAdapter implements RhDossiePort {
    private final EntityManager em;
    private final DocumentStoragePort storage;
    private final OperacaoService operation;
    private final ObjectMapper mapper;

    @Override @Transactional
    public Page<Document> documentos(long empresaId, Long usuarioId, Long funcionarioId, int page, int size, boolean incluirArquivados) {
        if (funcionarioId != null) funcionario(empresaId, funcionarioId);
        String where = " from RhDocumentoEntity e where e.empresaId=:t" + (funcionarioId == null ? "" : " and e.funcionarioId=:f") + (incluirArquivados ? "" : " and e.arquivado=false");
        var rows = em.createQuery("select e" + where + " order by e.id desc", RhDocumentoEntity.class);
        var count = em.createQuery("select count(e)" + where, Long.class);
        rows.setParameter("t", empresaId); count.setParameter("t", empresaId);
        if (funcionarioId != null) { rows.setParameter("f", funcionarioId); count.setParameter("f", funcionarioId); }
        audit("RH_CONSULTAR_DOCUMENTOS", "rh_funcionario", funcionarioId, usuarioId);
        var result = rows.setFirstResult(page * size).setMaxResults(size).getResultList().stream().map(RhDossieJpaAdapter::document).toList();
        return new Page<>(result, count.getSingleResult(), page, size);
    }

    @Override @Transactional
    public Document enviar(long empresaId, long usuarioId, Upload upload) {
        var employee = funcionario(empresaId, upload.funcionarioId());
        em.lock(employee, LockModeType.PESSIMISTIC_WRITE);
        int number = 1;
        String group = UUID.randomUUID().toString();
        if (upload.documentoAnteriorId() != null) {
            var old = own(RhDocumentoEntity.class, empresaId, upload.documentoAnteriorId());
            em.lock(old, LockModeType.PESSIMISTIC_WRITE);
            if (!employee.getId().equals(old.getFuncionarioId())) throw notFound();
            if (Boolean.TRUE.equals(old.getArquivado())) throw new ResponseStatusException(HttpStatus.CONFLICT, "Documento arquivado não aceita nova versão.");
            if (!old.getTitulo().equals(upload.titulo()) || !old.getCategoria().equals(upload.categoria()))
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Nova versão deve manter título e categoria.");
            var latest = em.createQuery("select max(e.numeroVersao) from RhDocumentoEntity e where e.empresaId=:t and e.funcionarioId=:f and e.grupo=:g", Integer.class)
                    .setParameter("t", empresaId).setParameter("f", employee.getId()).setParameter("g", old.getGrupo()).getSingleResult();
            if (!Objects.equals(latest, old.getNumeroVersao())) throw new ResponseStatusException(HttpStatus.CONFLICT, "Já existe uma versão mais recente. Atualize a lista.");
            number = latest + 1; group = old.getGrupo();
        }
        String key;
        try { key = storage.putRh(upload.conteudo()); }
        catch (java.io.IOException e) { throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Não foi possível armazenar o documento."); }
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override public void afterCompletion(int status) { if (status != STATUS_COMMITTED) try { storage.deleteRh(key); } catch (Exception ignored) { } }
        });
        var entity = new RhDocumentoEntity();
        entity.setEmpresaId(empresaId); entity.setFuncionarioId(employee.getId()); entity.setUsuarioId(usuarioId);
        entity.setGrupo(group); entity.setNumeroVersao(number); entity.setDocumentoAnteriorId(upload.documentoAnteriorId());
        entity.setTitulo(upload.titulo()); entity.setCategoria(upload.categoria()); entity.setNomeArquivo(upload.nomeArquivo());
        entity.setTipoArquivo(upload.tipoArquivo()); entity.setTamanho((long) upload.conteudo().length); entity.setSha256(upload.sha256());
        entity.setReferenciaArquivo(key); entity.setDataValidade(upload.dataValidade()); entity.setArquivado(false);
        em.persist(entity); em.flush(); audit("RH_ENVIAR_DOCUMENTO", "rh_documento", entity.getId(), usuarioId);
        return document(entity);
    }

    @Override @Transactional
    public Download baixar(long empresaId, long usuarioId, long documentoId) {
        var entity = own(RhDocumentoEntity.class, empresaId, documentoId);
        funcionario(empresaId, entity.getFuncionarioId());
        byte[] bytes;
        try { bytes = storage.readRh(entity.getReferenciaArquivo()); }
        catch (java.nio.file.NoSuchFileException e) { throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Arquivo privado indisponível."); }
        catch (java.io.IOException e) { throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Não foi possível ler o arquivo privado."); }
        if (bytes.length != entity.getTamanho() || !integridade(bytes, entity.getSha256()))
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Integridade do arquivo divergente. Restaure uma cópia verificada antes de utilizar.");
        audit("RH_BAIXAR_DOCUMENTO", "rh_documento", entity.getId(), usuarioId);
        return new Download(entity.getNomeArquivo(), bytes);
    }

    @Override @Transactional
    public Document arquivar(long empresaId, long usuarioId, long documentoId, boolean arquivado, long versao) {
        var entity = own(RhDocumentoEntity.class, empresaId, documentoId);
        em.lock(entity, LockModeType.PESSIMISTIC_WRITE);
        if (entity.getVersao() != versao) throw new ResponseStatusException(HttpStatus.CONFLICT, "Documento alterado. Atualize a lista.");
        entity.setArquivado(arquivado); em.flush();
        audit(arquivado ? "RH_ARQUIVAR_DOCUMENTO" : "RH_REATIVAR_DOCUMENTO", "rh_documento", documentoId, usuarioId);
        return document(entity);
    }

    @Override @Transactional
    public Page<Map<String, Object>> historico(long empresaId, Long usuarioId, Long funcionarioId, int page, int size) {
        if (funcionarioId != null) funcionario(empresaId, funcionarioId);
        String where = " from RhHistoricoEntity e where e.empresaId=:t" + (funcionarioId == null ? "" : " and e.funcionarioId=:f");
        var rows = em.createQuery("select e" + where + " order by e.id desc", RhHistoricoEntity.class);
        var count = em.createQuery("select count(e)" + where, Long.class);
        rows.setParameter("t", empresaId); count.setParameter("t", empresaId);
        if (funcionarioId != null) { rows.setParameter("f", funcionarioId); count.setParameter("f", funcionarioId); }
        List<Map<String, Object>> items = new ArrayList<>();
        for (var entity : rows.setFirstResult(page * size).setMaxResults(size).getResultList()) {
            Map<String, Object> value = new LinkedHashMap<>();
            value.put("id", entity.getId()); value.put("funcionarioId", entity.getFuncionarioId()); value.put("usuarioId", entity.getUsuarioId());
            var actor = em.find(UsuarioEntity.class, entity.getUsuarioId());
            value.put("responsavel", actor == null ? "Usuário #" + entity.getUsuarioId() : actor.getNome());
            value.put("tipo", entity.getTipo()); value.put("motivo", entity.getMotivo()); value.put("dataReferencia", entity.getDataReferencia()); value.put("registradoEm", entity.getCriadoEm());
            value.put("camposAlterados", entity.getCamposAlterados() == null || entity.getCamposAlterados().isEmpty() ? List.of() : List.of(entity.getCamposAlterados().split(",")));
            try {
                value.put("anterior", entity.getEstadoAnterior() == null ? null : mapper.readTree(entity.getEstadoAnterior()));
                value.put("atual", mapper.readTree(entity.getEstadoAtual()));
            } catch (java.io.IOException ex) { throw new IllegalStateException("Histórico RH armazenado em formato inválido.", ex); }
            items.add(value);
        }
        audit("RH_CONSULTAR_HISTORICO", "rh_funcionario", funcionarioId, usuarioId);
        return new Page<>(items, count.getSingleResult(), page, size);
    }

    private RhFuncionarioEntity funcionario(long empresaId, Long id) { return own(RhFuncionarioEntity.class, empresaId, id); }
    private <T extends RhBase> T own(Class<T> type, long empresaId, Long id) {
        var entity = em.find(type, id);
        if (entity == null || !Long.valueOf(empresaId).equals(entity.getEmpresaId())) throw notFound();
        return entity;
    }
    private ResponseStatusException notFound() { return new ResponseStatusException(HttpStatus.NOT_FOUND); }
    private void audit(String action, String entity, Long id, Long actor) { if (actor != null) operation.audit(action, entity, id, actor); }
    private boolean integridade(byte[] bytes, String expected) {
        try { return MessageDigest.isEqual(HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes)).getBytes(StandardCharsets.US_ASCII), expected.getBytes(StandardCharsets.US_ASCII)); }
        catch (Exception e) { return false; }
    }
    private static Document document(RhDocumentoEntity e) {
        return new Document(e.getId(), e.getEmpresaId(), e.getCriadoEm(), e.getVersao(), e.getFuncionarioId(), e.getUsuarioId(), e.getGrupo(), e.getNumeroVersao(), e.getDocumentoAnteriorId(), e.getTitulo(), e.getCategoria(), e.getNomeArquivo(), e.getTipoArquivo(), e.getTamanho(), e.getSha256(), e.getDataValidade(), e.getArquivado());
    }
}
