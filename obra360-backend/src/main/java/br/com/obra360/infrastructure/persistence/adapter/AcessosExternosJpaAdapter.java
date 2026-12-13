package br.com.obra360.infrastructure.persistence.adapter;

import br.com.obra360.application.port.out.AcessosExternosPort;
import br.com.obra360.application.service.NotificacaoService;
import br.com.obra360.application.service.OperacaoService;
import br.com.obra360.application.service.GarantiaWorkflowService;
import br.com.obra360.domain.entity.AcessoExternoEntity;
import br.com.obra360.domain.entity.FornecedorB2BEntity;
import br.com.obra360.domain.entity.UnidadeImobiliariaEntity;
import br.com.obra360.domain.entity.UsuarioEntity;
import br.com.obra360.domain.entity.RequisicaoCompraEntity;
import br.com.obra360.domain.entity.ItemEstoqueEntity;
import br.com.obra360.domain.entity.CotacaoB2BEntity;
import br.com.obra360.domain.entity.GarantiaPosVendaEntity;
import br.com.obra360.domain.security.PerfisConta;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import java.util.Objects;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;

@Repository
@RequiredArgsConstructor
public class AcessosExternosJpaAdapter implements AcessosExternosPort {
    private final EntityManager em;
    private final OperacaoService operation;
    private final NotificacaoService notifications;
    private final GarantiaWorkflowService warrantyWorkflow;

    @Override
    @Transactional(readOnly = true)
    public PaginaAcessos listar(Long empresaId, int page, int size) {
        var rows = em.createQuery("""
                select a.id, a.usuarioId, u.nome, a.perfil, a.projetoObraId, p.nome,
                       a.unidadeImobiliariaId, unit.codigoUnidade, a.fornecedorB2bId, supplier.razaoSocial
                from AcessoExternoEntity a
                left join UsuarioEntity u on u.id=a.usuarioId and u.empresaId=a.empresaId
                left join ProjetoObraEntity p on p.id=a.projetoObraId and p.empresaId=a.empresaId
                left join UnidadeImobiliariaEntity unit on unit.id=a.unidadeImobiliariaId and unit.projetoObraId=a.projetoObraId
                left join FornecedorB2BEntity supplier on supplier.id=a.fornecedorB2bId and supplier.empresaId=a.empresaId
                where a.empresaId=:tenant order by a.id desc
                """, Object[].class).setParameter("tenant", empresaId)
                .setFirstResult(page * size).setMaxResults(size).getResultList();
        List<AcessoListagem> items = rows.stream().map(row -> new AcessoListagem(
                (Long) row[0], (Long) row[1], (String) row[2], (String) row[3], (Long) row[4],
                (String) row[5], (Long) row[6], (String) row[7], (Long) row[8], (String) row[9])).toList();
        long total = em.createQuery("select count(a) from AcessoExternoEntity a where a.empresaId=:tenant", Long.class)
                .setParameter("tenant", empresaId).getSingleResult();
        return new PaginaAcessos(items, total, page, size);
    }

    @Override
    @Transactional
    public ResultadoConcessao conceder(Long empresaId, Long usuarioId, Long projetoObraId,
                                        Long unidadeId, Long fornecedorId, Long autorId) {
        var user = operation.member(usuarioId);
        var project = operation.project(projetoObraId);
        if (!PerfisConta.externo(user.getPerfil())) return new ResultadoConcessao(null, Falha.PERFIL_INTERNO);
        if ("CLIENTE".equals(user.getPerfil()) && unidadeId == null)
            return new ResultadoConcessao(null, Falha.UNIDADE_OBRIGATORIA);
        if (Set.of("FORNECEDOR", "LOCADOR_MAQUINAS").contains(user.getPerfil()) && fornecedorId == null)
            return new ResultadoConcessao(null, Falha.FORNECEDOR_OBRIGATORIO);
        if (unidadeId != null) {
            var unit = em.find(UnidadeImobiliariaEntity.class, unidadeId);
            if (unit == null || !projetoObraId.equals(unit.getProjetoObraId()))
                return new ResultadoConcessao(null, Falha.UNIDADE_INVALIDA);
        }
        if (fornecedorId != null) {
            var supplier = em.find(FornecedorB2BEntity.class, fornecedorId, LockModeType.PESSIMISTIC_WRITE);
            if (supplier == null || !user.getEmpresaId().equals(supplier.getEmpresaId()))
                return new ResultadoConcessao(null, Falha.FORNECEDOR_INVALIDO);
        }
        var existing = em.createQuery("select a from AcessoExternoEntity a where a.usuarioId=:usuario and a.projetoObraId=:projeto and a.perfil=:perfil", AcessoExternoEntity.class)
                .setParameter("usuario", user.getId()).setParameter("projeto", projetoObraId)
                .setParameter("perfil", user.getPerfil()).getResultList();
        for (var access : existing) {
            if (Objects.equals(access.getUnidadeImobiliariaId(), unidadeId)
                    && Objects.equals(access.getFornecedorB2bId(), fornecedorId))
                return new ResultadoConcessao(toAcesso(access), null);
        }
        var access = AcessoExternoEntity.builder().empresaId(user.getEmpresaId()).usuarioId(user.getId())
                .perfil(user.getPerfil()).projetoObraId(projetoObraId).unidadeImobiliariaId(unidadeId)
                .fornecedorB2bId(fornecedorId).build();
        em.persist(access);
        operation.audit("CONCEDER_ACESSO", "acesso_externo", access.getId(), autorId);
        notifications.sendOnce(user.getId(), "acesso:" + access.getId() + ":concedido",
                "Seu acesso ao projeto " + project.getNome() + " foi concedido.");
        notifications.notifyProject(projetoObraId, autorId,
                "acesso:" + access.getId() + ":gestao", "Acesso externo concedido a " + user.getNome()
                        + " no projeto " + project.getNome() + ".", Set.of("SUPER_ADMIN", "GERENTE_OBRA", "ENGENHEIRO"));
        return new ResultadoConcessao(toAcesso(access), null);
    }

    @Override
    @Transactional
    public boolean revogar(Long empresaId, Long acessoId, Long autorId) {
        var access = em.find(AcessoExternoEntity.class, acessoId, LockModeType.PESSIMISTIC_WRITE);
        if (access == null || !empresaId.equals(access.getEmpresaId())) return false;
        Long projectId = access.getProjetoObraId();
        Long userId = access.getUsuarioId();
        String projectName = operation.project(projectId).getNome();
        var user = em.find(UsuarioEntity.class, userId);
        String name = user == null ? "usuário externo" : user.getNome();
        em.remove(access);
        operation.audit("REVOGAR_ACESSO", "acesso_externo", acessoId, autorId);
        notifications.sendOnce(userId, "acesso:" + acessoId + ":revogado",
                "Seu acesso ao projeto " + projectName + " foi revogado.");
        notifications.notifyProject(projectId, autorId, "acesso:" + acessoId + ":gestao:revogado",
                "Acesso externo de " + name + " revogado no projeto " + projectName + ".",
                Set.of("SUPER_ADMIN", "GERENTE_OBRA", "ENGENHEIRO"));
        return true;
    }

    @Override
    @Transactional
    public ResultadoReserva reservar(Long empresaId, Long usuarioId, Long unidadeId) {
        var user = operation.member(usuarioId);
        var unit = em.find(UnidadeImobiliariaEntity.class, unidadeId, LockModeType.PESSIMISTIC_WRITE);
        if (unit == null) return ResultadoReserva.NAO_ENCONTRADA;
        boolean linked = em.createQuery("select count(a) from AcessoExternoEntity a where a.usuarioId=:u and a.empresaId=:t and a.perfil=:r and a.projetoObraId=:p", Long.class)
                .setParameter("u", user.getId()).setParameter("t", empresaId).setParameter("r", user.getPerfil())
                .setParameter("p", unit.getProjetoObraId()).getSingleResult() > 0;
        if (!linked) return ResultadoReserva.NAO_ENCONTRADA;
        if (!"DISPONIVEL".equals(unit.getStatusVenda())) return ResultadoReserva.INDISPONIVEL;
        unit.setStatusVenda("RESERVADO");
        unit.setReservaUsuarioId(user.getId());
        operation.audit("RESERVAR_UNIDADE", "unidade_imobiliaria", unidadeId, user.getId());
        return ResultadoReserva.RESERVADA;
    }

    @Override
    @Transactional
    public ResultadoProposta propor(Long empresaId, Long usuarioId, Long acessoId, Long requisicaoId,
                                     java.math.BigDecimal valor, int prazoDias, String codigo, Long autorId) {
        var user = operation.member(usuarioId);
        var access = em.createQuery("select a from AcessoExternoEntity a where a.id=:id and a.usuarioId=:u and a.empresaId=:t and a.perfil=:r", AcessoExternoEntity.class)
                .setParameter("id", acessoId).setParameter("u", user.getId()).setParameter("t", empresaId)
                .setParameter("r", user.getPerfil()).getResultStream().findFirst().orElse(null);
        if (access == null || access.getFornecedorB2bId() == null)
            return new ResultadoProposta(null, FalhaProposta.ACESSO_INVALIDO);
        var request = em.find(RequisicaoCompraEntity.class, requisicaoId, LockModeType.PESSIMISTIC_WRITE);
        if (request == null || !empresaId.equals(request.getEmpresaId()) || !"COTACAO".equals(request.getStatus()))
            return new ResultadoProposta(null, FalhaProposta.REQUISICAO_INVALIDA);
        var item = em.find(ItemEstoqueEntity.class, request.getItemEstoqueId());
        if (item == null || !empresaId.equals(item.getEmpresaId()) || !access.getProjetoObraId().equals(item.getProjetoObraId()))
            return new ResultadoProposta(null, FalhaProposta.ITEM_INVALIDO);
        boolean duplicate = em.createQuery("select count(c) from CotacaoB2BEntity c where c.empresaId=:t and c.requisicaoCompraId=:r and c.fornecedorB2bId=:f", Long.class)
                .setParameter("t", empresaId).setParameter("r", request.getId())
                .setParameter("f", access.getFornecedorB2bId()).getSingleResult() > 0;
        if (duplicate) return new ResultadoProposta(null, FalhaProposta.DUPLICADA);
        var quote = CotacaoB2BEntity.builder().empresaId(empresaId).requisicaoCompraId(request.getId())
                .fornecedorB2bId(access.getFornecedorB2bId()).codigoCotacao(codigo).valorProposta(valor)
                .prazoEntregaDias(prazoDias).statusCotacao("EM_ANALISE").build();
        em.persist(quote);
        operation.audit("ENVIAR_PROPOSTA", "cotacao_b2b", quote.getId(), autorId);
        return new ResultadoProposta(toCotacao(quote), null);
    }

    @Override
    @Transactional
    public Chamado abrirChamado(Long empresaId, Long clienteId, Long unidadeId, String descricao, String categoria) {
        var client = operation.member(clienteId);
        var unit = em.find(UnidadeImobiliariaEntity.class, unidadeId);
        if (unit == null) return null;
        long linked = em.createQuery("select count(a) from AcessoExternoEntity a where a.usuarioId=:u and a.empresaId=:t and a.perfil='CLIENTE' and a.unidadeImobiliariaId=:unit and a.projetoObraId=:project", Long.class)
                .setParameter("u", client.getId()).setParameter("t", empresaId)
                .setParameter("unit", unidadeId).setParameter("project", unit.getProjetoObraId()).getSingleResult();
        if (linked == 0) return null;
        operation.project(unit.getProjetoObraId());
        return toChamado(warrantyWorkflow.create(unidadeId, client.getId(), descricao, categoria, client.getId()));
    }

    private static Acesso toAcesso(AcessoExternoEntity access) {
        return new Acesso(access.getId(), access.getEmpresaId(), access.getUsuarioId(), access.getPerfil(),
                access.getProjetoObraId(), access.getUnidadeImobiliariaId(), access.getFornecedorB2bId());
    }

    private static Cotacao toCotacao(br.com.obra360.domain.entity.CotacaoB2BEntity quote) {
        return new Cotacao(quote.getId(), quote.getEmpresaId(), quote.getFornecedorB2bId(),
                quote.getRequisicaoCompraId(), quote.getCodigoCotacao(), quote.getValorProposta(),
                quote.getPrazoEntregaDias(), quote.getStatusCotacao(), quote.getDataCriacao());
    }

    private static Chamado toChamado(GarantiaPosVendaEntity ticket) {
        return new Chamado(ticket.getId(), ticket.getUnidadeImobiliariaId(), ticket.getUsuarioClienteId(),
                ticket.getCodigoChamado(), ticket.getDescricaoDefeito(), ticket.getCategoriaDefeito(),
                ticket.getStatusChamado(), ticket.getDataAbertura(), ticket.getDataAtendimento(),
                ticket.getCoberturaId(), ticket.getSituacaoCobertura(), ticket.getMotivoAvaliacao(),
                ticket.getAvaliadorId(), ticket.getVistoriaEm(), ticket.getResponsavelVistoriaId(),
                ticket.getOrdemServicoId());
    }
}
