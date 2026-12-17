package br.com.obra360.infrastructure.persistence.adapter;

import br.com.obra360.application.model.PlantaPublicadaDetalhe;
import br.com.obra360.application.model.PlantaPublicadaResumo;
import br.com.obra360.application.port.out.PlantasPublicadasClientePort;
import br.com.obra360.application.service.ModeloDocumento;
import br.com.obra360.domain.entity.ModeloRevisaoEntity;
import br.com.obra360.domain.entity.UnidadeImobiliariaEntity;
import br.com.obra360.domain.entity.UsuarioEntity;
import jakarta.persistence.EntityManager;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.util.List;

@Repository
@Transactional(readOnly = true)
public class PlantasPublicadasClienteJpaAdapter implements PlantasPublicadasClientePort {
    private static final String PUBLISHED_PLANS = """
        from ModeloObraEntity m join ModeloRevisaoEntity r
        on r.modeloId=m.id and r.empresaId=m.empresaId and r.numero=coalesce(m.revisaoPublicada,m.revisao)
        where m.empresaId=:empresa and m.projetoObraId=:obra and m.unidadePublicadaId=:unidade
        and m.arquivado=false
        """;
    private final EntityManager entityManager;
    private final ObjectMapper objectMapper;

    public PlantasPublicadasClienteJpaAdapter(EntityManager entityManager, ObjectMapper objectMapper) {
        this.entityManager = entityManager;
        this.objectMapper = objectMapper;
    }

    @Override
    public List<PlantaPublicadaResumo> listar(long empresaId, long clienteId, long unidadeId) {
        var unit = authorizedUnit(empresaId, clienteId, unidadeId);
        return entityManager.createQuery("select m.id, r.nome, r.numero " + PUBLISHED_PLANS + " order by r.nome, m.id", Object[].class)
                .setParameter("empresa", empresaId).setParameter("obra", unit.getProjetoObraId())
                .setParameter("unidade", unidadeId).getResultList().stream()
                .map(row -> new PlantaPublicadaResumo((Long) row[0], (String) row[1], (Integer) row[2])).toList();
    }

    @Override
    public PlantaPublicadaDetalhe buscar(long empresaId, long clienteId, long unidadeId, long modeloId) {
        var unit = authorizedUnit(empresaId, clienteId, unidadeId);
        var revision = entityManager.createQuery("select r " + PUBLISHED_PLANS + " and m.id=:modelo", ModeloRevisaoEntity.class)
                .setParameter("empresa", empresaId).setParameter("obra", unit.getProjetoObraId())
                .setParameter("unidade", unidadeId).setParameter("modelo", modeloId).getResultList()
                .stream().findFirst().orElseThrow(this::missing);
        try {
            return new PlantaPublicadaDetalhe(modeloId, revision.getNome(), revision.getNumero(),
                    objectMapper.readValue(revision.getDocumento(), ModeloDocumento.class));
        } catch (JsonProcessingException failure) {
            throw new IllegalStateException("Documento de modelo inválido no banco.", failure);
        }
    }

    private UnidadeImobiliariaEntity authorizedUnit(long empresaId, long clienteId, long unidadeId) {
        var client = entityManager.find(UsuarioEntity.class, clienteId);
        if (client == null || !Long.valueOf(empresaId).equals(client.getEmpresaId())
                || !Boolean.TRUE.equals(client.getAtivo()) || !"CLIENTE".equals(client.getPerfil())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }
        var unit = entityManager.find(UnidadeImobiliariaEntity.class, unidadeId);
        if (unit == null) throw missing();
        boolean projectBelongsToCompany = entityManager.createQuery(
                        "select count(p) from ProjetoObraEntity p where p.id=:project and p.empresaId=:tenant", Long.class)
                .setParameter("project", unit.getProjetoObraId()).setParameter("tenant", empresaId).getSingleResult() > 0;
        boolean accessGranted = entityManager.createQuery(
                        "select count(a) from AcessoExternoEntity a where a.usuarioId=:user and a.empresaId=:tenant " +
                                "and a.perfil='CLIENTE' and a.projetoObraId=:project and a.unidadeImobiliariaId=:unit", Long.class)
                .setParameter("user", clienteId).setParameter("tenant", empresaId)
                .setParameter("project", unit.getProjetoObraId()).setParameter("unit", unidadeId).getSingleResult() > 0;
        if (!projectBelongsToCompany || !accessGranted) throw missing();
        return unit;
    }

    private ResponseStatusException missing() {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, "Registro não vinculado à sua conta.");
    }
}
