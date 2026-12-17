package br.com.obra360.infrastructure.persistence.adapter;

import br.com.obra360.application.model.MedicaoFisicaAnexoConteudo;
import br.com.obra360.application.model.MedicaoFisicaAnexoResumo;
import br.com.obra360.application.port.out.MedicaoFisicaAnexoPort;
import br.com.obra360.application.port.out.MedicaoFisicaArquivoStoragePort;
import br.com.obra360.domain.entity.LogAuditoriaEntity;
import br.com.obra360.domain.entity.MedicaoFisicaAnexoEntity;
import br.com.obra360.domain.entity.MedicaoFisicaEntity;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.List;
import java.util.Optional;

@Repository
@Transactional
public class MedicaoFisicaAnexoJpaAdapter implements MedicaoFisicaAnexoPort {
    private final EntityManager entityManager;
    private final MedicaoFisicaArquivoStoragePort storage;

    public MedicaoFisicaAnexoJpaAdapter(EntityManager entityManager, MedicaoFisicaArquivoStoragePort storage) {
        this.entityManager = entityManager;
        this.storage = storage;
    }

    @Override
    public MedicaoFisicaAnexoResumo anexar(long empresaId, long usuarioId, long medicaoId, String nomeArquivo,
                                           String mime, byte[] conteudo, String sha256) {
        var medicao = entityManager.createQuery("select m from MedicaoFisicaEntity m where m.id=:id and m.empresaId=:empresa", MedicaoFisicaEntity.class)
            .setParameter("id", medicaoId).setParameter("empresa", empresaId).setLockMode(LockModeType.PESSIMISTIC_WRITE)
            .getResultStream().findFirst().orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        if (!"EM_MEDICAO".equals(medicao.getStatus()))
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Anexe evidências antes da aprovação da medição.");
        long quantidade = entityManager.createQuery("select count(a) from MedicaoFisicaAnexoEntity a where a.empresaId=:empresa and a.medicaoId=:medicao", Long.class)
            .setParameter("empresa", empresaId).setParameter("medicao", medicaoId).getSingleResult();
        if (quantidade >= 20) throw new ResponseStatusException(HttpStatus.CONFLICT, "Limite de 20 anexos por medição.");

        try {
            String chave = storage.armazenar(empresaId, conteudo);
            var anexo = MedicaoFisicaAnexoEntity.builder().empresaId(empresaId).medicaoId(medicaoId).usuarioId(usuarioId)
                .nomeArquivo(nomeArquivo).arquivoKey(chave).sha256(sha256).mime(mime).tamanho((long) conteudo.length).build();
            entityManager.persist(anexo);
            entityManager.flush();
            entityManager.persist(LogAuditoriaEntity.builder().empresaId(empresaId).usuarioId(usuarioId)
                .acao("ANEXAR_EVIDENCIA_MEDICAO").entidadeAfetada("medicao_fisica_anexo").entidadeId(anexo.getId()).build());
            entityManager.flush();
            return new MedicaoFisicaAnexoResumo(anexo.getId(), anexo.getNomeArquivo(), anexo.getMime(), anexo.getTamanho(),
                anexo.getSha256(), anexo.getUsuarioId(), String.valueOf(anexo.getCriadoEm()));
        } catch (ResponseStatusException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Não foi possível armazenar o anexo.");
        }
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<MedicaoFisicaAnexoConteudo> baixar(long empresaId, long medicaoId, long anexoId) {
        var anexos = entityManager.createQuery("select a from MedicaoFisicaAnexoEntity a where a.id=:anexo and a.empresaId=:empresa and a.medicaoId=:medicao", MedicaoFisicaAnexoEntity.class)
            .setParameter("anexo", anexoId).setParameter("empresa", empresaId).setParameter("medicao", medicaoId).getResultList();
        if (anexos.isEmpty()) return Optional.empty();
        var anexo = anexos.get(0);
        try {
            byte[] conteudo = storage.carregar(empresaId, anexo.getArquivoKey());
            if (!sha256(conteudo).equalsIgnoreCase(anexo.getSha256()))
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Integridade do anexo divergente.");
            return Optional.of(new MedicaoFisicaAnexoConteudo(anexo.getNomeArquivo(), anexo.getMime(), conteudo));
        } catch (ResponseStatusException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Anexo indisponível no armazenamento.");
        }
    }

    private String sha256(byte[] conteudo) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(conteudo));
        } catch (java.security.NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 indisponível.", ex);
        }
    }
}
