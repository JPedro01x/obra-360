package br.com.obra360.infrastructure.persistence.adapter;

import br.com.obra360.application.model.ProjetoConfiguracaoResumo;
import br.com.obra360.application.port.out.ConsultarConfiguracaoProjetoPort;
import br.com.obra360.domain.entity.*;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.persistence.EntityManager;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.*;

@Repository
public class ConsultarConfiguracaoProjetoJpaAdapter implements ConsultarConfiguracaoProjetoPort {
    private static final TypeReference<LinkedHashMap<String, Object>> MAP_TYPE = new TypeReference<>() {};
    private final EntityManager entityManager;
    private final ObjectMapper mapper;

    public ConsultarConfiguracaoProjetoJpaAdapter(EntityManager entityManager, ObjectMapper mapper) {
        this.entityManager = entityManager;
        this.mapper = mapper;
    }

    @Override
    @Transactional(readOnly = true)
    public ProjetoConfiguracaoResumo consultar(long empresaId, long projetoId, boolean incluirModelos, boolean incluirClientes) {
        var projeto = entityManager.createQuery("select p from ProjetoObraEntity p where p.id=:id and p.empresaId=:tenant", ProjetoObraEntity.class)
            .setParameter("id", projetoId).setParameter("tenant", empresaId).setMaxResults(1).getResultList().stream().findFirst()
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Obra não encontrada nesta empresa."));

        long staff = count("select count(f) from RhFuncionarioEntity f where f.empresaId=:tenant and f.projetoObraId=:project and f.situacao='ATIVO'", empresaId, projetoId);
        long engineer = entityManager.createQuery("select count(u) from UsuarioEntity u where u.id=:id and u.empresaId=:tenant and u.ativo=true", Long.class)
            .setParameter("id", projeto.getEngenheiroResponsavelId()).setParameter("tenant", empresaId).getSingleResult();
        long engineerLinked = entityManager.createQuery("select count(f) from RhFuncionarioEntity f where f.empresaId=:tenant and f.projetoObraId=:project and f.usuarioId=:engineerId and f.situacao='ATIVO'", Long.class)
            .setParameter("tenant", empresaId).setParameter("project", projetoId).setParameter("engineerId", projeto.getEngenheiroResponsavelId()).getSingleResult();
        if (engineer > 0 && engineerLinked == 0) staff++;
        long teams = count("select count(e) from EquipeTrabalhoEntity e where e.projetoObraId=:project and e.arquivado=false", empresaId, projetoId);
        var planned = entityManager.createQuery("from MaterialPlanejadoObraEntity e where e.projetoObraId=:project order by e.id", MaterialPlanejadoObraEntity.class)
            .setParameter("project", projetoId).getResultList();
        long stages = count("select count(e) from EtapaCronogramaEntity e where e.projetoObraId=:project", empresaId, projetoId);
        var modelDocuments = entityManager.createQuery("select e.documento from ModeloObraEntity e where e.empresaId=:tenant and e.projetoObraId=:project and e.arquivado=false", String.class)
            .setParameter("tenant", empresaId).setParameter("project", projetoId).getResultList();
        long drawings = modelDocuments.stream().filter(this::hasDrawing).count();
        long clients = count("select count(a) from AcessoExternoEntity a where a.empresaId=:tenant and a.projetoObraId=:project and a.perfil='CLIENTE' and a.unidadeImobiliariaId in (select u.id from UnidadeImobiliariaEntity u where u.projetoObraId=:project)", empresaId, projetoId);
        var exemptions = entityManager.createQuery("select e from ProjetoConfiguracaoEtapaEntity e where e.empresaId=:tenant and e.projetoObraId=:project", ProjetoConfiguracaoEtapaEntity.class)
            .setParameter("tenant", empresaId).setParameter("project", projetoId).getResultList();
        Map<String, ProjetoConfiguracaoEtapaEntity> byStep = new HashMap<>();
        exemptions.forEach(row -> byStep.put(row.getEtapa(), row));

        Map<String, Long> quantities = Map.of("responsaveis", staff, "equipe", teams, "materiais", (long) planned.size(),
            "cronograma", stages, "planta2d", drawings, "cliente", clients);
        List<Map<String, Object>> steps = new ArrayList<>();
        for (String key : List.of("responsaveis", "equipe", "materiais", "cronograma", "planta2d", "cliente")) {
            long quantity = quantities.get(key);
            var exemption = byStep.get(key);
            var row = new LinkedHashMap<String, Object>();
            row.put("etapa", key);
            row.put("status", quantity > 0 ? "CONCLUIDA" : exemption != null ? "NAO_SE_APLICA" : "PENDENTE");
            row.put("quantidade", quantity);
            if (exemption != null) row.put("motivoDispensa", exemption.getJustificativa());
            steps.add(row);
        }

        var schedule = entityManager.createQuery("from EtapaCronogramaEntity e where e.projetoObraId=:project order by e.ordemExecucao, e.id", EtapaCronogramaEntity.class)
            .setParameter("project", projetoId).setMaxResults(100).getResultList();
        var result = new LinkedHashMap<String, Object>();
        result.put("projetoObraId", projetoId);
        result.put("etapas", steps);
        result.put("inicio", projeto.getDataInicio());
        result.put("entrega", projeto.getDataPrevisaoFim());
        result.put("cronograma", toMaps(schedule));
        result.put("materiais", toMaps(planned));
        result.put("equipes", toMaps(entityManager.createQuery("from EquipeTrabalhoEntity e where e.projetoObraId=:project and e.arquivado=false order by e.nomeEquipe, e.id", EquipeTrabalhoEntity.class)
            .setParameter("project", projetoId).setMaxResults(100).getResultList()));
        if (incluirModelos) {
            result.put("modelos", entityManager.createQuery("select new map(e.id as id, e.nome as nome) from ModeloObraEntity e where e.empresaId=:tenant and e.projetoObraId=:project and e.arquivado=false order by e.id", Map.class)
                .setParameter("tenant", empresaId).setParameter("project", projetoId).setMaxResults(100).getResultList());
        }
        if (incluirClientes) {
            result.put("clientes", entityManager.createQuery("select new map(a.id as id, u.nome as nome, unit.codigoUnidade as unidade, unit.id as unidadeId) from AcessoExternoEntity a join UsuarioEntity u on u.id=a.usuarioId and u.empresaId=a.empresaId join UnidadeImobiliariaEntity unit on unit.id=a.unidadeImobiliariaId and unit.projetoObraId=a.projetoObraId where a.empresaId=:tenant and a.projetoObraId=:project and a.perfil='CLIENTE' order by u.nome, a.id", Map.class)
                .setParameter("tenant", empresaId).setParameter("project", projetoId).setMaxResults(100).getResultList());
        }
        return new ProjetoConfiguracaoResumo(result);
    }

    private long count(String jpql, long empresaId, long projetoId) {
        var query = entityManager.createQuery(jpql, Long.class).setParameter("project", projetoId);
        if (query.getParameters().stream().anyMatch(parameter -> "tenant".equals(parameter.getName()))) query.setParameter("tenant", empresaId);
        return query.getSingleResult();
    }

    private List<Map<String, Object>> toMaps(List<?> entities) {
        return entities.stream().map(entity -> (Map<String, Object>) mapper.convertValue(entity, MAP_TYPE)).toList();
    }

    private boolean hasDrawing(String value) {
        try {
            JsonNode document = mapper.readTree(value);
            return document.path("elementos").isArray() && !document.path("elementos").isEmpty();
        } catch (Exception ignored) {
            return false;
        }
    }
}
