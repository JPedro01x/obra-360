package br.com.obra360.infrastructure.persistence.adapter;

import br.com.obra360.application.exception.AcessosExternosException;
import br.com.obra360.application.port.out.AcessosExternosPort;
import br.com.obra360.application.port.out.PortalExternoConsultaPort;
import br.com.obra360.application.service.ModeloDocumentoService;
import br.com.obra360.application.service.OperacaoService;
import br.com.obra360.domain.entity.AcessoExternoEntity;
import br.com.obra360.domain.entity.CotacaoB2BEntity;
import br.com.obra360.domain.entity.GarantiaPosVendaEntity;
import br.com.obra360.domain.entity.UnidadeImobiliariaEntity;
import br.com.obra360.domain.entity.UsuarioEntity;
import br.com.obra360.domain.entity.ModeloObraEntity;
import br.com.obra360.domain.entity.ModeloRevisaoEntity;
import br.com.obra360.domain.entity.EtapaCronogramaEntity;
import br.com.obra360.domain.entity.ContratoServicoEntity;
import br.com.obra360.domain.entity.RequisicaoCompraEntity;
import br.com.obra360.domain.entity.ItemEstoqueEntity;
import br.com.obra360.domain.security.PerfisConta;
import jakarta.persistence.EntityManager;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
@RequiredArgsConstructor
public class PortalExternoConsultaJpaAdapter implements PortalExternoConsultaPort {
    private final EntityManager em;
    private final OperacaoService operation;
    private final ModeloDocumentoService modelDocuments;

    private static final String PUBLIC_PLANS = """
        from ModeloObraEntity m join ModeloRevisaoEntity r
        on r.modeloId=m.id and r.empresaId=m.empresaId and r.numero=coalesce(m.revisaoPublicada,m.revisao)
        where m.empresaId=:empresa and m.projetoObraId=:obra and m.unidadePublicadaId=:unidade
        and m.arquivado=false
        """;

    @Override
    @Transactional(readOnly = true)
    public List<Plano> listarPlantas(Long empresaId, Long clienteId, Long unidadeId) {
        var client = cliente(empresaId, clienteId);
        var unit = unidadeVinculada(empresaId, unidadeId, client);
        return em.createQuery("select m.id, r.nome, r.numero " + PUBLIC_PLANS + " order by r.nome, m.id", Object[].class)
                .setParameter("empresa", client.getEmpresaId()).setParameter("obra", unit.getProjetoObraId())
                .setParameter("unidade", unidadeId).getResultList().stream()
                .map(row -> new Plano((Long) row[0], (String) row[1], ((Number) row[2]).intValue())).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public DocumentoPlano consultarPlanta(Long empresaId, Long clienteId, Long unidadeId, Long modeloId) {
        var client = cliente(empresaId, clienteId);
        var unit = unidadeVinculada(empresaId, unidadeId, client);
        var revision = em.createQuery("select r " + PUBLIC_PLANS + " and m.id=:modelo", ModeloRevisaoEntity.class)
                .setParameter("empresa", client.getEmpresaId()).setParameter("obra", unit.getProjetoObraId())
                .setParameter("unidade", unidadeId).setParameter("modelo", modeloId).getResultStream()
                .findFirst().orElseThrow(this::notFound);
        return new DocumentoPlano(modeloId, revision.getNome(), revision.getNumero(),
                modelDocuments.decode(revision.getDocumento()));
    }

    @Override
    @Transactional(readOnly = true)
    public Resumo consultarResumo(Long empresaId, Long usuarioId) {
        var user = em.find(UsuarioEntity.class, usuarioId);
        if (user == null || !empresaId.equals(user.getEmpresaId()) || !PerfisConta.externo(user.getPerfil())) throw forbidden();
        var accesses = acessos(user);
        List<Projeto> projects = new ArrayList<>();
        List<Unidade> units = new ArrayList<>();
        List<Contrato> contracts = new ArrayList<>();
        List<Cotacao> quotes = new ArrayList<>();
        List<Requisicao> requestsView = new ArrayList<>();
        List<AcessosExternosPort.Chamado> tickets = new ArrayList<>();
        Set<Long> seenProjects = new HashSet<>(), seenUnits = new HashSet<>(), seenContracts = new HashSet<>(),
                seenQuotes = new HashSet<>(), seenRequests = new HashSet<>();

        for (var access : accesses) {
            var project = operation.project(access.projetoObraId());
            if (seenProjects.add(project.getId())) {
                var average = em.createQuery("select avg(e.percentualExecutado) from EtapaCronogramaEntity e where e.projetoObraId=:project", Double.class)
                        .setParameter("project", project.getId()).getSingleResult();
                projects.add(new Projeto(project.getId(), project.getNome(), project.getDataPrevisaoFim(), average));
            }
            List<UnidadeImobiliariaEntity> allowedUnits = new ArrayList<>();
            if ("CLIENTE".equals(user.getPerfil()) && access.unidadeImobiliariaId() != null) {
                var unit = em.find(UnidadeImobiliariaEntity.class, access.unidadeImobiliariaId());
                if (unit != null && project.getId().equals(unit.getProjetoObraId())) allowedUnits.add(unit);
            } else if ("CORRETOR".equals(user.getPerfil())) {
                allowedUnits = em.createQuery("select u from UnidadeImobiliariaEntity u where u.projetoObraId=:project", UnidadeImobiliariaEntity.class)
                        .setParameter("project", project.getId()).getResultList();
            }
            for (var unit : allowedUnits) {
                if (seenUnits.add(unit.getId())) {
                    units.add(new Unidade(unit.getId(), project.getId(), unit.getCodigoUnidade(), unit.getStatusVenda(),
                            unit.getAreaPrivativaM2(), unit.getValorTabela(), user.getId().equals(unit.getReservaUsuarioId())));
                    if ("CLIENTE".equals(user.getPerfil())) {
                        tickets.addAll(em.createQuery("select g from GarantiaPosVendaEntity g where g.unidadeImobiliariaId=:unit and g.usuarioClienteId=:client order by g.id desc", GarantiaPosVendaEntity.class)
                                .setParameter("unit", unit.getId()).setParameter("client", user.getId()).getResultList().stream()
                                .map(PortalExternoConsultaJpaAdapter::toChamado).toList());
                    }
                }
            }
            if (Set.of("FORNECEDOR", "LOCADOR_MAQUINAS").contains(user.getPerfil()) && access.fornecedorB2bId() != null) {
                for (var contract : em.createQuery("select c from ContratoServicoEntity c where c.empresaId=:tenant and c.projetoObraId=:project and c.fornecedorB2bId=:supplier", ContratoServicoEntity.class)
                        .setParameter("tenant", user.getEmpresaId()).setParameter("project", project.getId())
                        .setParameter("supplier", access.fornecedorB2bId()).getResultList()) {
                    if (seenContracts.add(contract.getId()))
                        contracts.add(new Contrato(contract.getNumeroContrato(), contract.getValorTotal(), contract.getDataTermino()));
                }
                for (var quote : em.createQuery("select c from CotacaoB2BEntity c where c.empresaId=:tenant and c.fornecedorB2bId=:supplier", CotacaoB2BEntity.class)
                        .setParameter("tenant", user.getEmpresaId()).setParameter("supplier", access.fornecedorB2bId()).getResultList()) {
                    if (seenQuotes.add(quote.getId()))
                        quotes.add(new Cotacao(quote.getCodigoCotacao(), quote.getValorProposta(), quote.getPrazoEntregaDias(), quote.getStatusCotacao()));
                }
                var pending = em.createQuery("select r,i.nome,r.quantidade from RequisicaoCompraEntity r, ItemEstoqueEntity i where r.itemEstoqueId=i.id and r.empresaId=:tenant and i.empresaId=:tenant and i.projetoObraId=:project and r.status='COTACAO' and not exists (select c.id from CotacaoB2BEntity c where c.empresaId=:tenant and c.requisicaoCompraId=r.id and c.fornecedorB2bId=:supplier) order by r.dataCriacao desc", Object[].class)
                        .setParameter("tenant", user.getEmpresaId()).setParameter("project", project.getId())
                        .setParameter("supplier", access.fornecedorB2bId()).setMaxResults(100).getResultList();
                for (var row : pending) {
                    var request = (RequisicaoCompraEntity) row[0];
                    if (seenRequests.add(request.getId()))
                        requestsView.add(new Requisicao(request.getId(), access.id(), (String) row[1],
                                (java.math.BigDecimal) row[2], project.getId()));
                }
            }
        }
        return new Resumo(user.getPerfil(), accesses, projects, units, contracts, quotes, requestsView, tickets);
    }

    private UsuarioEntity cliente(Long empresaId, Long clienteId) {
        var user = em.find(UsuarioEntity.class, clienteId);
        if (user == null || !empresaId.equals(user.getEmpresaId()) || !PerfisConta.externo(user.getPerfil())) throw forbidden();
        return user;
    }

    private UnidadeImobiliariaEntity unidadeVinculada(Long empresaId, Long unidadeId, UsuarioEntity client) {
        var unit = em.find(UnidadeImobiliariaEntity.class, unidadeId);
        boolean linked = acessos(client).stream().anyMatch(access -> unidadeId.equals(access.unidadeImobiliariaId())
                && unit != null && unit.getProjetoObraId().equals(access.projetoObraId()));
        if (!linked) throw notFound();
        operation.project(unit.getProjetoObraId());
        return unit;
    }

    private List<AcessosExternosPort.Acesso> acessos(UsuarioEntity user) {
        return em.createQuery("select a from AcessoExternoEntity a where a.usuarioId=:user and a.empresaId=:tenant and a.perfil=:profile", AcessoExternoEntity.class)
                .setParameter("user", user.getId()).setParameter("tenant", user.getEmpresaId())
                .setParameter("profile", user.getPerfil()).getResultList().stream()
                .map(a -> new AcessosExternosPort.Acesso(a.getId(), a.getEmpresaId(), a.getUsuarioId(), a.getPerfil(),
                        a.getProjetoObraId(), a.getUnidadeImobiliariaId(), a.getFornecedorB2bId())).toList();
    }

    private AcessosExternosException forbidden() {
        return new AcessosExternosException(AcessosExternosException.Codigo.PROIBIDO, "Acesso não autorizado.");
    }
    private AcessosExternosException notFound() {
        return new AcessosExternosException(AcessosExternosException.Codigo.NAO_ENCONTRADO, "Registro não vinculado à sua conta.");
    }
    private static AcessosExternosPort.Chamado toChamado(GarantiaPosVendaEntity ticket) {
        return new AcessosExternosPort.Chamado(ticket.getId(), ticket.getUnidadeImobiliariaId(), ticket.getUsuarioClienteId(),
                ticket.getCodigoChamado(), ticket.getDescricaoDefeito(), ticket.getCategoriaDefeito(), ticket.getStatusChamado(),
                ticket.getDataAbertura(), ticket.getDataAtendimento(), ticket.getCoberturaId(), ticket.getSituacaoCobertura(),
                ticket.getMotivoAvaliacao(), ticket.getAvaliadorId(), ticket.getVistoriaEm(), ticket.getResponsavelVistoriaId(),
                ticket.getOrdemServicoId());
    }
}
