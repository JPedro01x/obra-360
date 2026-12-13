package br.com.obra360.infrastructure.persistence.adapter;

import br.com.obra360.application.port.out.ConvitesPort;
import br.com.obra360.application.service.LicencaService;
import br.com.obra360.application.service.OperacaoService;
import br.com.obra360.domain.entity.ConviteEntity;
import br.com.obra360.domain.entity.EmpresaEntity;
import br.com.obra360.domain.entity.LogAuditoriaEntity;
import br.com.obra360.domain.entity.UsuarioEntity;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import java.time.OffsetDateTime;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
@RequiredArgsConstructor
public class ConvitesJpaAdapter implements ConvitesPort {
    private final EntityManager em;
    private final PasswordEncoder encoder;
    private final LicencaService licenca;
    private final OperacaoService operations;

    @Override
    @Transactional(readOnly = true)
    public List<Convite> listar(Long empresaId) {
        return em.createQuery("select c from ConviteEntity c where c.empresaId=:empresa order by c.criadoEm desc", ConviteEntity.class)
                .setParameter("empresa", empresaId).setMaxResults(100).getResultList().stream()
                .map(c -> new Convite(c.getId(), c.getEmail(), c.getPerfil(), c.getExpiraEm(), c.isUsado(), c.isRevogado()))
                .toList();
    }

    @Override
    @Transactional
    public Criacao criar(Novo convite) {
        licenca.user(convite.empresaId(), false);
        em.find(EmpresaEntity.class, convite.empresaId(), LockModeType.PESSIMISTIC_WRITE);
        long users = em.createQuery("select count(u) from UsuarioEntity u where lower(u.email)=:email", Long.class)
                .setParameter("email", convite.email()).getSingleResult();
        if (users > 0) return Criacao.EMAIL_INDISPONIVEL;
        var active = em.createQuery("select c from ConviteEntity c where c.empresaId=:empresa and c.usado=false and c.revogado=false and c.expiraEm>:now", ConviteEntity.class)
                .setParameter("empresa", convite.empresaId()).setParameter("now", convite.criadoEm()).getResultList();
        if (active.size() >= 20) return Criacao.LIMITE_ATINGIDO;
        if (active.stream().anyMatch(c -> c.getEmail().equals(convite.email()))) return Criacao.CONVITE_ATIVO;

        var entity = new ConviteEntity();
        entity.setId(convite.id());
        entity.setTokenHash(convite.tokenHash());
        entity.setEmpresaId(convite.empresaId());
        entity.setEmail(convite.email());
        entity.setPerfil(convite.perfil());
        entity.setCriadoEm(convite.criadoEm());
        entity.setExpiraEm(convite.expiraEm());
        em.persist(entity);
        operations.audit("CRIAR_CONVITE", "empresa", convite.empresaId(), convite.usuarioCriadorId());
        return Criacao.CRIADO;
    }

    @Override
    @Transactional
    public boolean revogar(String conviteId, Long empresaId, Long usuarioId) {
        var entity = em.find(ConviteEntity.class, conviteId, LockModeType.PESSIMISTIC_WRITE);
        if (entity == null || !empresaId.equals(entity.getEmpresaId())) return false;
        entity.setRevogado(true);
        operations.audit("REVOGAR_CONVITE", "empresa", entity.getEmpresaId(), usuarioId);
        return true;
    }

    @Override
    @Transactional
    public Aceite aceitar(String tokenHash, String nome, String senha, OffsetDateTime agora) {
        var matches = em.createQuery("select c from ConviteEntity c where c.tokenHash=:hash", ConviteEntity.class)
                .setParameter("hash", tokenHash).setMaxResults(1).getResultList();
        if (matches.isEmpty()) return Aceite.INVALIDO;
        var convite = em.find(ConviteEntity.class, matches.get(0).getId(), LockModeType.PESSIMISTIC_WRITE);
        if (convite == null || convite.isUsado() || convite.isRevogado() || !convite.getExpiraEm().isAfter(agora))
            return Aceite.INVALIDO;

        licenca.user(convite.getEmpresaId(), true);
        var usuario = UsuarioEntity.builder().empresaId(convite.getEmpresaId()).email(convite.getEmail())
                .nome(nome).senhaHash(encoder.encode(senha)).perfil(convite.getPerfil()).ativo(true).build();
        em.persist(usuario);
        convite.setUsado(true);
        em.flush();
        em.persist(LogAuditoriaEntity.builder().empresaId(convite.getEmpresaId()).usuarioId(usuario.getId())
                .acao("ACEITAR_CONVITE").entidadeAfetada("usuario").entidadeId(usuario.getId()).build());
        return Aceite.ACEITO;
    }
}
