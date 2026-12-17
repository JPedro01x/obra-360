package br.com.obra360.infrastructure.persistence.adapter;

import br.com.obra360.application.model.IdentidadeGoogleVerificada;
import br.com.obra360.application.port.out.AutenticarGooglePort;
import br.com.obra360.domain.entity.LogAuditoriaEntity;
import br.com.obra360.domain.entity.UsuarioEntity;
import br.com.obra360.infrastructure.security.JwtService;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.OffsetDateTime;
import java.util.Locale;

@Repository
public class AutenticarGoogleJpaAdapter implements AutenticarGooglePort {
    private final EntityManager entityManager;
    private final JwtService tokens;

    public AutenticarGoogleJpaAdapter(EntityManager entityManager, JwtService tokens) {
        this.entityManager = entityManager;
        this.tokens = tokens;
    }

    @Override
    @Transactional
    public String autenticar(IdentidadeGoogleVerificada identidade) {
        var linked = entityManager.createQuery("select u from UsuarioEntity u where u.googleSubject = :subject", UsuarioEntity.class)
            .setParameter("subject", identidade.subject())
            .setLockMode(LockModeType.PESSIMISTIC_WRITE)
            .getResultList();
        UsuarioEntity user = linked.isEmpty() ? registeredAccount(identidade) : linked.get(0);
        if (!Boolean.TRUE.equals(user.getAtivo()) ||
                (user.getBloqueadoAte() != null && user.getBloqueadoAte().isAfter(OffsetDateTime.now()))) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        }
        if (user.getGoogleSubject() == null) bind(user, identidade.subject());
        return tokens.issue(user);
    }

    private UsuarioEntity registeredAccount(IdentidadeGoogleVerificada identidade) {
        var candidates = entityManager.createQuery("select u from UsuarioEntity u where lower(u.email) = :email", UsuarioEntity.class)
            .setParameter("email", identidade.email().trim().toLowerCase(Locale.ROOT))
            .setLockMode(LockModeType.PESSIMISTIC_WRITE)
            .getResultList();
        if (candidates.size() == 1) {
            UsuarioEntity user = candidates.get(0);
            if (identidade.subject().equals(user.getGoogleSubject()) || user.getGoogleSubject() == null) return user;
        }
        throw new ResponseStatusException(HttpStatus.FORBIDDEN,
            "Não foi possível associar esta conta Google a um cadastro único do Obra360.");
    }

    private void bind(UsuarioEntity user, String subject) {
        user.setGoogleSubject(subject);
        user.setGoogleLoginAutorizado(false);
        entityManager.persist(LogAuditoriaEntity.builder().empresaId(user.getEmpresaId()).usuarioId(user.getId())
            .acao("VINCULAR_GOOGLE").entidadeAfetada("usuario").entidadeId(user.getId()).build());
    }
}
