package br.com.obra360.infrastructure.persistence.adapter;

import br.com.obra360.application.model.AcessoExterno;
import br.com.obra360.application.model.NovoAcessoExterno;
import br.com.obra360.application.port.out.GerenciarAcessoExternoPort;
import br.com.obra360.application.port.out.ProjetoOperationalNotificationsPort;
import br.com.obra360.domain.entity.*;
import br.com.obra360.domain.security.PerfisConta;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.Objects;
import java.util.Set;

@Repository
public class GerenciarAcessoExternoJpaAdapter implements GerenciarAcessoExternoPort {
    private static final Set<String> MANAGEMENT_PROFILES = Set.of("SUPER_ADMIN", "GERENTE_OBRA", "ENGENHEIRO");
    private final EntityManager entityManager;
    private final ProjetoOperationalNotificationsPort notifications;

    public GerenciarAcessoExternoJpaAdapter(EntityManager entityManager,
                                             ProjetoOperationalNotificationsPort notifications) {
        this.entityManager = entityManager;
        this.notifications = notifications;
    }

    @Override
    @Transactional
    public AcessoExterno conceder(long empresaId, long usuarioAutorId, NovoAcessoExterno request) {
        var user = entityManager.createQuery(
                        "select u from UsuarioEntity u where u.id=:id and u.empresaId=:tenant and u.ativo=true",
                        UsuarioEntity.class)
                .setParameter("id", request.usuarioId()).setParameter("tenant", empresaId)
                .setLockMode(LockModeType.PESSIMISTIC_WRITE).getResultList().stream().findFirst()
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Registro não encontrado nesta empresa."));
        if (!PerfisConta.externo(user.getPerfil())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Selecione um usuário com perfil externo.");
        }
        var project = entityManager.createQuery(
                        "select p from ProjetoObraEntity p where p.id=:id and p.empresaId=:tenant",
                        ProjetoObraEntity.class)
                .setParameter("id", request.projetoObraId()).setParameter("tenant", empresaId)
                .setLockMode(LockModeType.PESSIMISTIC_WRITE).getResultList().stream().findFirst()
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Registro não encontrado nesta empresa."));

        if ("CLIENTE".equals(user.getPerfil()) && request.unidadeImobiliariaId() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Vincule a unidade do cliente.");
        }
        if (Set.of("FORNECEDOR", "LOCADOR_MAQUINAS").contains(user.getPerfil()) && request.fornecedorB2bId() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Vincule o fornecedor da conta.");
        }
        if (request.unidadeImobiliariaId() != null) {
            var unit = entityManager.find(UnidadeImobiliariaEntity.class, request.unidadeImobiliariaId());
            if (unit == null || !request.projetoObraId().equals(unit.getProjetoObraId())) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unidade deve pertencer à obra selecionada.");
            }
        }
        if (request.fornecedorB2bId() != null) {
            var supplier = entityManager.find(FornecedorB2BEntity.class, request.fornecedorB2bId(), LockModeType.PESSIMISTIC_WRITE);
            if (supplier == null || !Long.valueOf(empresaId).equals(supplier.getEmpresaId())) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Fornecedor não encontrado nesta empresa.");
            }
        }
        var existing = entityManager.createQuery(
                        "select a from AcessoExternoEntity a where a.usuarioId=:user and a.projetoObraId=:project and a.perfil=:profile and a.empresaId=:tenant",
                        AcessoExternoEntity.class)
                .setParameter("user", user.getId()).setParameter("project", request.projetoObraId())
                .setParameter("profile", user.getPerfil()).setParameter("tenant", empresaId).getResultList();
        for (var access : existing) {
            if (Objects.equals(access.getUnidadeImobiliariaId(), request.unidadeImobiliariaId())
                    && Objects.equals(access.getFornecedorB2bId(), request.fornecedorB2bId())) {
                return toModel(access);
            }
        }

        var access = AcessoExternoEntity.builder().empresaId(empresaId).usuarioId(user.getId())
                .perfil(user.getPerfil()).projetoObraId(project.getId())
                .unidadeImobiliariaId(request.unidadeImobiliariaId())
                .fornecedorB2bId(request.fornecedorB2bId()).build();
        entityManager.persist(access);
        entityManager.flush();
        entityManager.persist(LogAuditoriaEntity.builder().empresaId(empresaId).usuarioId(usuarioAutorId)
                .acao("CONCEDER_ACESSO").entidadeAfetada("acesso_externo").entidadeId(access.getId()).build());
        notifications.sendOnce(user.getId(), "acesso:" + access.getId() + ":concedido",
                "Seu acesso ao projeto " + project.getNome() + " foi concedido.");
        notifications.notifyProject(project.getId(), usuarioAutorId, "acesso:" + access.getId() + ":gestao",
                "Acesso externo concedido a " + user.getNome() + " no projeto " + project.getNome() + ".", MANAGEMENT_PROFILES);
        return toModel(access);
    }

    @Override
    @Transactional
    public void revogar(long empresaId, long usuarioAutorId, long acessoId) {
        var access = entityManager.find(AcessoExternoEntity.class, acessoId, LockModeType.PESSIMISTIC_WRITE);
        if (access == null || !Long.valueOf(empresaId).equals(access.getEmpresaId())) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Registro não vinculado à sua conta.");
        }
        var project = entityManager.createQuery(
                        "select p from ProjetoObraEntity p where p.id=:id and p.empresaId=:tenant",
                        ProjetoObraEntity.class)
                .setParameter("id", access.getProjetoObraId()).setParameter("tenant", empresaId)
                .getResultList().stream().findFirst()
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Registro não vinculado à sua conta."));
        var user = entityManager.find(UsuarioEntity.class, access.getUsuarioId());
        String userName = user == null ? "usuário externo" : user.getNome();
        Long recipient = access.getUsuarioId();
        Long projectId = project.getId();
        entityManager.remove(access);
        entityManager.persist(LogAuditoriaEntity.builder().empresaId(empresaId).usuarioId(usuarioAutorId)
                .acao("REVOGAR_ACESSO").entidadeAfetada("acesso_externo").entidadeId(acessoId).build());
        notifications.sendOnce(recipient, "acesso:" + acessoId + ":revogado",
                "Seu acesso ao projeto " + project.getNome() + " foi revogado.");
        notifications.notifyProject(projectId, usuarioAutorId, "acesso:" + acessoId + ":gestao:revogado",
                "Acesso externo de " + userName + " revogado no projeto " + project.getNome() + ".", MANAGEMENT_PROFILES);
    }

    private static AcessoExterno toModel(AcessoExternoEntity access) {
        return new AcessoExterno(access.getId(), access.getEmpresaId(), access.getUsuarioId(), access.getPerfil(),
                access.getProjetoObraId(), access.getUnidadeImobiliariaId(), access.getFornecedorB2bId());
    }
}
