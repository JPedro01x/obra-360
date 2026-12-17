package br.com.obra360.infrastructure.persistence.adapter;

import br.com.obra360.application.model.NovoConvitePersistencia;
import br.com.obra360.application.port.out.ConvitesMutationPort;
import br.com.obra360.application.service.LicencaService;
import br.com.obra360.application.service.OperacaoService;
import br.com.obra360.domain.entity.ConviteEntity;
import br.com.obra360.domain.entity.EmpresaEntity;
import br.com.obra360.domain.entity.LogAuditoriaEntity;
import br.com.obra360.domain.entity.UsuarioEntity;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import java.time.OffsetDateTime;
import java.util.Locale;
import java.util.UUID;

@Repository
public class ConvitesJpaMutationAdapter implements ConvitesMutationPort {
    private final EntityManager entityManager;
    private final PasswordEncoder passwordEncoder;
    private final LicencaService licenca;
    private final OperacaoService operacoes;

    public ConvitesJpaMutationAdapter(EntityManager entityManager, PasswordEncoder passwordEncoder,
        LicencaService licenca, OperacaoService operacoes) {
        this.entityManager = entityManager; this.passwordEncoder = passwordEncoder; this.licenca = licenca; this.operacoes = operacoes;
    }

    @Override @Transactional
    public String criar(NovoConvitePersistencia convite) {
        licenca.user(convite.empresaId(), false);
        entityManager.find(EmpresaEntity.class, convite.empresaId(), LockModeType.PESSIMISTIC_WRITE);
        if (entityManager.createQuery("select count(u) from UsuarioEntity u where lower(u.email)=:email", Long.class)
            .setParameter("email", convite.email()).getSingleResult() > 0)
            throw new ResponseStatusException(HttpStatus.CONFLICT, "E-mail indisponível para um novo convite.");
        var ativos = entityManager.createQuery("select c from ConviteEntity c where c.empresaId=:empresa and c.usado=false and c.revogado=false and c.expiraEm>:agora", ConviteEntity.class)
            .setParameter("empresa", convite.empresaId()).setParameter("agora", OffsetDateTime.now()).getResultList();
        if (ativos.size() >= 20 || ativos.stream().anyMatch(c -> c.getEmail().equals(convite.email())))
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Já há convite ativo para este e-mail ou o limite de 20 convites foi atingido.");
        var entity = new ConviteEntity(); entity.setId(UUID.randomUUID().toString()); entity.setTokenHash(convite.tokenHash());
        entity.setEmpresaId(convite.empresaId()); entity.setEmail(convite.email()); entity.setPerfil(convite.perfil());
        entity.setCriadoEm(convite.criadoEm()); entity.setExpiraEm(convite.expiraEm()); entityManager.persist(entity);
        operacoes.audit("CRIAR_CONVITE", "empresa", entity.getEmpresaId(), convite.operadorId());
        return entity.getId();
    }

    @Override @Transactional
    public void revogar(long empresaId, String conviteId, long operadorId) {
        var entity = entityManager.find(ConviteEntity.class, conviteId, LockModeType.PESSIMISTIC_WRITE);
        if (entity == null || !entity.getEmpresaId().equals(empresaId)) throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        entity.setRevogado(true);
        operacoes.audit("REVOGAR_CONVITE", "empresa", entity.getEmpresaId(), operadorId);
    }

    @Override @Transactional
    public void aceitar(String tokenHash, String nome, String senha) {
        var matches = entityManager.createQuery("select c from ConviteEntity c where c.tokenHash=:hash", ConviteEntity.class)
            .setParameter("hash", tokenHash).getResultList();
        if (matches.isEmpty()) throw invalidInvite();
        var invite = matches.getFirst();
        licenca.user(invite.getEmpresaId(), true);
        entityManager.refresh(invite, LockModeType.PESSIMISTIC_WRITE);
        if (invite.isUsado() || invite.isRevogado() || !invite.getExpiraEm().isAfter(OffsetDateTime.now())) throw invalidInvite();
        var user = UsuarioEntity.builder().empresaId(invite.getEmpresaId()).email(invite.getEmail()).nome(nome)
            .senhaHash(passwordEncoder.encode(senha)).perfil(invite.getPerfil()).ativo(true).build();
        entityManager.persist(user); invite.setUsado(true); entityManager.flush();
        entityManager.persist(LogAuditoriaEntity.builder().empresaId(invite.getEmpresaId()).usuarioId(user.getId())
            .acao("ACEITAR_CONVITE").entidadeAfetada("usuario").entidadeId(user.getId()).build());
    }

    private static ResponseStatusException invalidInvite() {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, "Convite inválido ou expirado.");
    }
}
