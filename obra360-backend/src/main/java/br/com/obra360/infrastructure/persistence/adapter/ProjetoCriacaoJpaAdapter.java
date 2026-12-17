package br.com.obra360.infrastructure.persistence.adapter;

import br.com.obra360.application.model.ProjetoCriado;
import br.com.obra360.application.model.ProjetoNovo;
import br.com.obra360.application.port.out.ProjetoCriacaoPort;
import br.com.obra360.domain.entity.LogAuditoriaEntity;
import br.com.obra360.domain.entity.ProjetoObraEntity;
import br.com.obra360.domain.entity.UsuarioEntity;
import br.com.obra360.application.service.LicencaService;
import br.com.obra360.application.service.PlanningDates;
import jakarta.persistence.EntityManager;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.Objects;
import java.util.Set;

@Repository
public class ProjetoCriacaoJpaAdapter implements ProjetoCriacaoPort {
    private final EntityManager entityManager;
    private final LicencaService licenses;
    private final PlanningDates dates;

    public ProjetoCriacaoJpaAdapter(EntityManager entityManager, LicencaService licenses, PlanningDates dates) {
        this.entityManager = entityManager;
        this.licenses = licenses;
        this.dates = dates;
    }

    @Override
    @Transactional
    public ProjetoCriado criar(long empresaId, long usuarioAutorId, ProjetoNovo input) {
        licenses.project(empresaId);
        dates.newPeriod(input.dataInicio(), input.dataPrevisaoFim());

        UsuarioEntity engineer = entityManager.find(UsuarioEntity.class, input.engenheiroResponsavelId());
        if (engineer == null || !Objects.equals(engineer.getEmpresaId(), empresaId)
                || !Boolean.TRUE.equals(engineer.getAtivo())
                || !Set.of("ENGENHEIRO", "GERENTE_OBRA").contains(engineer.getPerfil())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Informe um engenheiro ativo da sua empresa.");
        }

        ProjetoObraEntity project = ProjetoObraEntity.builder().empresaId(empresaId)
                .engenheiroResponsavelId(engineer.getId()).nome(input.nome()).vgvEstimado(input.vgvEstimado())
                .areaTotalM2(input.areaTotalM2()).dataInicio(input.dataInicio())
                .dataPrevisaoFim(input.dataPrevisaoFim()).build();
        entityManager.persist(project);
        entityManager.persist(LogAuditoriaEntity.builder().empresaId(empresaId).usuarioId(usuarioAutorId)
                .acao("CRIAR_PROJETO").entidadeAfetada("projeto_obra").entidadeId(project.getId()).build());
        return new ProjetoCriado(project.getId(), project.getEmpresaId(), project.getEngenheiroResponsavelId(),
                project.getNome(), project.getVgvEstimado(), project.getAreaTotalM2(), project.getDataInicio(),
                project.getDataPrevisaoFim(), project.getDataCriacao(), project.isArquivado());
    }
}
