package br.com.obra360.infrastructure.persistence.adapter;

import br.com.obra360.application.model.MedicaoFisicaComando;
import br.com.obra360.application.model.MedicaoFisicaRegistro;
import br.com.obra360.application.port.out.MedicaoFisicaMutationPort;
import br.com.obra360.domain.entity.EtapaCronogramaEntity;
import br.com.obra360.domain.entity.LogAuditoriaEntity;
import br.com.obra360.domain.entity.MedicaoFisicaEntity;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;


@Repository
@Transactional
public class MedicaoFisicaMutationJpaAdapter implements MedicaoFisicaMutationPort {
    private final EntityManager entityManager;

    public MedicaoFisicaMutationJpaAdapter(EntityManager entityManager) {
        this.entityManager = entityManager;
    }

    @Override
    public MedicaoFisicaRegistro criar(long empresaId, long usuarioId, MedicaoFisicaComando.Nova comando) {
        projeto(empresaId, comando.projetoObraId());
        var etapa = etapa(comando.etapaCronogramaId(), comando.projetoObraId(), true);
        Long duplicadas = entityManager.createQuery("select count(m) from MedicaoFisicaEntity m where m.empresaId=:t and m.etapaCronogramaId=:e and m.competencia=:c", Long.class)
            .setParameter("t", empresaId).setParameter("e", comando.etapaCronogramaId()).setParameter("c", comando.competencia()).getSingleResult();
        if (duplicadas > 0) throw new ResponseStatusException(HttpStatus.CONFLICT, "Já existe medição desta etapa para a competência informada.");
        if (comando.percentualMedido().compareTo(etapa.getPercentualExecutado()) < 0)
            throw new ResponseStatusException(HttpStatus.CONFLICT, "O avanço medido não pode ser menor que o avanço registrado na etapa.");
        var medicao = MedicaoFisicaEntity.builder().empresaId(empresaId).projetoObraId(comando.projetoObraId())
            .etapaCronogramaId(comando.etapaCronogramaId()).competencia(comando.competencia()).descricao(comando.descricao().trim())
            .quantidade(comando.quantidade()).unidade(comando.unidade().trim()).percentualAnterior(etapa.getPercentualExecutado())
            .percentualMedido(comando.percentualMedido()).valorMedido(comando.valorMedido()).status("EM_MEDICAO")
            .criadoPor(usuarioId).build();
        entityManager.persist(medicao);
        registrarEvento(empresaId, medicao, usuarioId, "CRIADA", null, medicao.getStatus());
        auditar(empresaId, usuarioId, "CRIAR_MEDICAO_FISICA", medicao.getId());
        entityManager.flush();
        return registro(medicao);
    }

    @Override
    public MedicaoFisicaRegistro atualizar(long empresaId, long usuarioId, long medicaoId, MedicaoFisicaComando.Atualizacao comando) {
        var medicao = propria(empresaId, medicaoId, LockModeType.PESSIMISTIC_WRITE);
        if (!"EM_MEDICAO".equals(medicao.getStatus())) throw new ResponseStatusException(HttpStatus.CONFLICT, "Somente medições em análise podem ser editadas.");
        var etapa = etapa(medicao.getEtapaCronogramaId(), medicao.getProjetoObraId(), true);
        if (comando.percentualMedido().compareTo(etapa.getPercentualExecutado()) < 0)
            throw new ResponseStatusException(HttpStatus.CONFLICT, "O percentual já executado na etapa não pode ser reduzido.");
        medicao.setDescricao(comando.descricao().trim()); medicao.setQuantidade(comando.quantidade());
        medicao.setUnidade(comando.unidade().trim()); medicao.setPercentualMedido(comando.percentualMedido()); medicao.setValorMedido(comando.valorMedido());
        registrarEvento(empresaId, medicao, usuarioId, "EDITADA", "EM_MEDICAO", "EM_MEDICAO");
        auditar(empresaId, usuarioId, "ATUALIZAR_MEDICAO_FISICA", medicao.getId());
        entityManager.flush();
        return registro(medicao);
    }

    @Override
    public MedicaoFisicaRegistro aprovar(long empresaId, long usuarioId, long medicaoId) {
        var medicao = propria(empresaId, medicaoId, LockModeType.PESSIMISTIC_WRITE);
        exigirStatus(medicao, "EM_MEDICAO");
        var etapa = etapa(medicao.getEtapaCronogramaId(), medicao.getProjetoObraId(), true);
        if (etapa.getPercentualExecutado().compareTo(medicao.getPercentualAnterior()) != 0)
            throw new ResponseStatusException(HttpStatus.CONFLICT, "O avanço da etapa mudou desde esta medição. Atualize o percentual antes de aprovar.");
        etapa.setPercentualExecutado(medicao.getPercentualMedido()); medicao.setStatus("APROVADO_ENGENHEIRO"); medicao.setAprovadoPor(usuarioId);
        registrarEvento(empresaId, medicao, usuarioId, "APROVADA", "EM_MEDICAO", medicao.getStatus());
        auditar(empresaId, usuarioId, "APROVAR_MEDICAO_FISICA", medicao.getId());
        entityManager.flush();
        return registro(medicao);
    }

    @Override
    public MedicaoFisicaRegistro liberar(long empresaId, long usuarioId, long medicaoId) {
        var medicao = propria(empresaId, medicaoId, LockModeType.PESSIMISTIC_WRITE);
        exigirStatus(medicao, "APROVADO_ENGENHEIRO");
        medicao.setStatus("LIBERADO_FINANCEIRO"); medicao.setLiberadoPor(usuarioId);
        registrarEvento(empresaId, medicao, usuarioId, "LIBERADA_FINANCEIRO", "APROVADO_ENGENHEIRO", medicao.getStatus());
        auditar(empresaId, usuarioId, "LIBERAR_MEDICAO_FINANCEIRA", medicao.getId());
        entityManager.flush();
        return registro(medicao);
    }

    private MedicaoFisicaEntity propria(long empresaId, long medicaoId, LockModeType lock) {
        var query = entityManager.createQuery("select m from MedicaoFisicaEntity m where m.id=:id and m.empresaId=:empresa", MedicaoFisicaEntity.class)
            .setParameter("id", medicaoId).setParameter("empresa", empresaId).setLockMode(lock);
        return query.getResultStream().findFirst().orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }

    private void projeto(long empresaId, long projetoId) {
        boolean pertence = !entityManager.createQuery("select p.id from ProjetoObraEntity p where p.id=:id and p.empresaId=:empresa", Long.class)
            .setParameter("id", projetoId).setParameter("empresa", empresaId).setLockMode(LockModeType.PESSIMISTIC_WRITE)
            .setMaxResults(1).getResultList().isEmpty();
        if (!pertence) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Projeto não encontrado nesta empresa.");
    }

    private EtapaCronogramaEntity etapa(long etapaId, long projetoId, boolean lock) {
        var query = entityManager.createQuery("select e from EtapaCronogramaEntity e where e.id=:id and e.projetoObraId=:projeto", EtapaCronogramaEntity.class)
            .setParameter("id", etapaId).setParameter("projeto", projetoId);
        if (lock) query.setLockMode(LockModeType.PESSIMISTIC_WRITE);
        return query.getResultStream().findFirst().orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }

    private void exigirStatus(MedicaoFisicaEntity medicao, String status) {
        if (!status.equals(medicao.getStatus())) throw new ResponseStatusException(HttpStatus.CONFLICT, "A medição mudou de situação. Atualize a consulta.");
    }

    private void registrarEvento(long empresaId, MedicaoFisicaEntity medicao, long usuarioId, String acao, String anterior, String novo) {
        if (medicao.getEmpresaId() == null || empresaId != medicao.getEmpresaId()) throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        entityManager.createNativeQuery("insert into medicao_fisica_evento (empresa_id,medicao_id,usuario_id,acao,status_anterior,status_novo) values (:t,:m,:u,:a,:b,:d)")
            .setParameter("t", empresaId).setParameter("m", medicao.getId()).setParameter("u", usuarioId).setParameter("a", acao)
            .setParameter("b", anterior).setParameter("d", novo).executeUpdate();
    }

    private void auditar(long empresaId, long usuarioId, String acao, long medicaoId) {
        entityManager.persist(LogAuditoriaEntity.builder().empresaId(empresaId).usuarioId(usuarioId).acao(acao)
            .entidadeAfetada("medicao_fisica").entidadeId(medicaoId).build());
    }

    private MedicaoFisicaRegistro registro(MedicaoFisicaEntity m) {
        return new MedicaoFisicaRegistro(m.getId(), m.getEmpresaId(), m.getProjetoObraId(), m.getEtapaCronogramaId(), m.getCompetencia(),
            m.getDescricao(), m.getQuantidade(), m.getUnidade(), m.getPercentualAnterior(), m.getPercentualMedido(), m.getValorMedido(),
            m.getStatus(), m.getCriadoPor(), m.getAprovadoPor(), m.getLiberadoPor(), m.getCriadoEm(), m.getAtualizadoEm());
    }
}
