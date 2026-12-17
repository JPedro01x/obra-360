package br.com.obra360.infrastructure.persistence.adapter;

import br.com.obra360.application.model.GarantiaPosVendaResumo;
import br.com.obra360.application.model.NovaGarantiaPosVenda;
import br.com.obra360.application.model.NovaUnidadeImobiliaria;
import br.com.obra360.application.model.UnidadeImobiliariaResumo;
import br.com.obra360.application.port.out.VendasImobiliariasPort;
import br.com.obra360.domain.entity.GarantiaPosVendaEntity;
import br.com.obra360.domain.entity.UnidadeImobiliariaEntity;
import jakarta.persistence.EntityManager;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import java.util.List;
import java.util.UUID;

@Repository
public class VendasImobiliariasJpaAdapter implements VendasImobiliariasPort {
    private final EntityManager entityManager;

    public VendasImobiliariasJpaAdapter(EntityManager entityManager) { this.entityManager = entityManager; }

    @Override
    @Transactional
    public UnidadeImobiliariaResumo cadastrarUnidade(long empresaId, NovaUnidadeImobiliaria dados) {
        requireProject(empresaId, dados.projetoObraId());
        if (dados.reservaUsuarioId() != null && !userBelongsToCompany(empresaId, dados.reservaUsuarioId()))
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Usuário não encontrado nesta empresa.");
        var unidade = UnidadeImobiliariaEntity.builder().projetoObraId(dados.projetoObraId())
            .reservaUsuarioId(dados.reservaUsuarioId()).codigoUnidade(dados.codigoUnidade().trim())
            .areaPrivativaM2(dados.areaPrivativaM2()).valorTabela(dados.valorTabela())
            .statusVenda(normalizeStatus(dados.statusVenda())).sistemaAmortizacao(dados.sistemaAmortizacao())
            .indiceCorrecao(dados.indiceCorrecao()).build();
        entityManager.persist(unidade);
        entityManager.flush();
        return toResumo(unidade);
    }

    @Override
    @Transactional
    public GarantiaPosVendaResumo abrirGarantia(long empresaId, NovaGarantiaPosVenda dados) {
        UnidadeImobiliariaEntity unidade = findUnit(empresaId, dados.unidadeImobiliariaId());
        if (unidade == null || !userBelongsToCompany(empresaId, dados.usuarioClienteId()))
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Unidade ou cliente não encontrado nesta empresa.");
        String codigo = dados.codigoChamado() == null || dados.codigoChamado().isBlank()
            ? "GAR-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase()
            : dados.codigoChamado().trim();
        var garantia = GarantiaPosVendaEntity.builder().unidadeImobiliariaId(unidade.getId())
            .usuarioClienteId(dados.usuarioClienteId()).codigoChamado(codigo)
            .descricaoDefeito(dados.descricaoDefeito().trim()).categoriaDefeito(dados.categoriaDefeito().trim())
            .statusChamado("ABERTO").build();
        entityManager.persist(garantia);
        entityManager.flush();
        return toResumo(garantia);
    }

    @Override
    @Transactional(readOnly = true)
    public List<GarantiaPosVendaResumo> listarGarantias(long empresaId, long unidadeId) {
        if (findUnit(empresaId, unidadeId) == null)
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Unidade não encontrada nesta empresa.");
        return entityManager.createQuery("select g from GarantiaPosVendaEntity g where g.unidadeImobiliariaId=:unidade order by g.dataAbertura desc,g.id desc",
                GarantiaPosVendaEntity.class).setParameter("unidade", unidadeId).setMaxResults(1000).getResultList()
            .stream().map(VendasImobiliariasJpaAdapter::toResumo).toList();
    }

    private void requireProject(long empresaId, long projetoId) {
        boolean exists = !entityManager.createQuery("select p.id from ProjetoObraEntity p where p.id=:id and p.empresaId=:empresa", Long.class)
            .setParameter("id", projetoId).setParameter("empresa", empresaId).setMaxResults(1).getResultList().isEmpty();
        if (!exists) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Projeto não encontrado nesta empresa.");
    }

    private UnidadeImobiliariaEntity findUnit(long empresaId, long unidadeId) {
        return entityManager.createQuery("select u from UnidadeImobiliariaEntity u join ProjetoObraEntity p on p.id=u.projetoObraId " +
                "where u.id=:id and p.empresaId=:empresa", UnidadeImobiliariaEntity.class)
            .setParameter("id", unidadeId).setParameter("empresa", empresaId).setMaxResults(1).getResultStream().findFirst().orElse(null);
    }

    private boolean userBelongsToCompany(long empresaId, long userId) {
        return !entityManager.createQuery("select u.id from UsuarioEntity u where u.id=:id and u.empresaId=:empresa", Long.class)
            .setParameter("id", userId).setParameter("empresa", empresaId).setMaxResults(1).getResultList().isEmpty();
    }

    private static String normalizeStatus(String status) {
        if (status == null || status.isBlank()) return "DISPONIVEL";
        String normalized = status.trim().toUpperCase(java.util.Locale.ROOT);
        if (!List.of("DISPONIVEL", "RESERVADO", "VENDIDO").contains(normalized))
            throw new IllegalArgumentException("Status de venda inválido.");
        return normalized;
    }

    private static UnidadeImobiliariaResumo toResumo(UnidadeImobiliariaEntity u) {
        return new UnidadeImobiliariaResumo(u.getId(), u.getProjetoObraId(), u.getReservaUsuarioId(), u.getCodigoUnidade(),
            u.getAreaPrivativaM2(), u.getValorTabela(), u.getStatusVenda(), u.getSistemaAmortizacao(), u.getIndiceCorrecao(), u.getDataCriacao());
    }

    private static GarantiaPosVendaResumo toResumo(GarantiaPosVendaEntity g) {
        return new GarantiaPosVendaResumo(g.getId(), g.getUnidadeImobiliariaId(), g.getUsuarioClienteId(), g.getCodigoChamado(),
            g.getDescricaoDefeito(), g.getCategoriaDefeito(), g.getStatusChamado(), g.getDataAbertura(), g.getDataAtendimento(),
            g.getCoberturaId(), g.getSituacaoCobertura(), g.getMotivoAvaliacao(), g.getAvaliadorId(), g.getVistoriaEm(),
            g.getResponsavelVistoriaId(), g.getOrdemServicoId());
    }
}
