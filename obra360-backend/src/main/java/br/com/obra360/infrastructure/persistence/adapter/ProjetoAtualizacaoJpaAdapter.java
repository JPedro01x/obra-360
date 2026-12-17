package br.com.obra360.infrastructure.persistence.adapter;

import br.com.obra360.application.model.ProjetoAtualizacaoResultado;
import br.com.obra360.application.model.ProjetoCriado;
import br.com.obra360.application.model.ProjetoNovo;
import br.com.obra360.application.port.out.ProjetoAtualizacaoPort;
import br.com.obra360.application.service.PlanningDates;
import br.com.obra360.domain.entity.LogAuditoriaEntity;
import br.com.obra360.domain.entity.ProjetoObraEntity;
import br.com.obra360.domain.entity.UsuarioEntity;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.Objects;
import java.util.Set;

@Repository
public class ProjetoAtualizacaoJpaAdapter implements ProjetoAtualizacaoPort {
    private final EntityManager entityManager;
    private final PlanningDates dates;

    public ProjetoAtualizacaoJpaAdapter(EntityManager entityManager, PlanningDates dates) {
        this.entityManager = entityManager;
        this.dates = dates;
    }

    @Override
    @Transactional
    public ProjetoAtualizacaoResultado atualizar(long empresaId, long usuarioAutorId, long projetoId, ProjetoNovo input) {
        ProjetoObraEntity project = entityManager.find(ProjetoObraEntity.class, projetoId, LockModeType.PESSIMISTIC_WRITE);
        if (project == null || !Objects.equals(project.getEmpresaId(), empresaId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
        dates.changedPeriod(input.dataInicio(), input.dataPrevisaoFim(), project.getDataInicio(), project.getDataPrevisaoFim());
        UsuarioEntity engineer = entityManager.find(UsuarioEntity.class, input.engenheiroResponsavelId());
        if (engineer == null || !Objects.equals(project.getEmpresaId(), engineer.getEmpresaId())
                || !Boolean.TRUE.equals(engineer.getAtivo())
                || !Set.of("ENGENHEIRO", "GERENTE_OBRA").contains(engineer.getPerfil())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        }

        Long previousEngineerId = project.getEngenheiroResponsavelId();
        project.setNome(input.nome());
        project.setEngenheiroResponsavelId(engineer.getId());
        project.setVgvEstimado(input.vgvEstimado());
        project.setAreaTotalM2(input.areaTotalM2());
        project.setDataInicio(input.dataInicio());
        project.setDataPrevisaoFim(input.dataPrevisaoFim());
        entityManager.persist(LogAuditoriaEntity.builder().empresaId(empresaId).usuarioId(usuarioAutorId)
                .acao("ATUALIZAR_PROJETO").entidadeAfetada("projeto_obra").entidadeId(projetoId).build());

        ProjetoCriado response = new ProjetoCriado(project.getId(), project.getEmpresaId(), project.getEngenheiroResponsavelId(),
                project.getNome(), project.getVgvEstimado(), project.getAreaTotalM2(), project.getDataInicio(),
                project.getDataPrevisaoFim(), project.getDataCriacao(), project.isArquivado());
        return new ProjetoAtualizacaoResultado(response, previousEngineerId);
    }
}
