package br.com.obra360.infrastructure.persistence.adapter;

import br.com.obra360.application.port.out.AcessoGooglePort;
import br.com.obra360.domain.entity.LogAuditoriaEntity;
import br.com.obra360.domain.entity.UsuarioEntity;
import br.com.obra360.infrastructure.security.JwtService;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import java.time.OffsetDateTime;
import java.util.Optional;
import java.util.function.Function;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
@RequiredArgsConstructor
public class AcessoGoogleJpaAdapter implements AcessoGooglePort {
    private final EntityManager em;
    private final JwtService tokens;

    @Override
    @Transactional
    public <T> T emTransacao(Function<ContasBloqueadas, T> operacao) {
        return operacao.apply(new ContasBloqueadas() {
            @Override
            public Optional<Conta> porSubject(String subject) {
                return em.createQuery("select u from UsuarioEntity u where u.googleSubject = :subject", UsuarioEntity.class)
                    .setParameter("subject", subject).setLockMode(LockModeType.PESSIMISTIC_WRITE).getResultList()
                    .stream().findFirst().map(user -> new Credencial(user));
            }

            @Override
            public Optional<Conta> unicaPorEmail(String email) {
                var users = em.createQuery("select u from UsuarioEntity u where lower(u.email) = :email", UsuarioEntity.class)
                    .setParameter("email", email).setLockMode(LockModeType.PESSIMISTIC_WRITE).getResultList();
                return users.size() == 1 ? Optional.of(new Credencial(users.getFirst())) : Optional.empty();
            }

            @Override
            public Optional<Conta> porId(Long id) {
                return Optional.ofNullable(em.find(UsuarioEntity.class, id, LockModeType.PESSIMISTIC_WRITE))
                    .map(Credencial::new);
            }
        });
    }

    private final class Credencial implements Conta {
        private final UsuarioEntity user;

        private Credencial(UsuarioEntity user) {
            this.user = user;
        }

        @Override public String email() { return user.getEmail(); }
        @Override public String subject() { return user.getGoogleSubject(); }
        @Override public boolean ativa() { return Boolean.TRUE.equals(user.getAtivo()); }
        @Override public boolean primeiroAcessoAutorizado() { return user.isGoogleLoginAutorizado(); }
        @Override public OffsetDateTime bloqueadaAte() { return user.getBloqueadoAte(); }
        @Override public String emitirToken() { return tokens.issue(user); }

        @Override
        public void vincular(String subject) {
            user.setGoogleSubject(subject);
            user.setGoogleLoginAutorizado(false);
            em.persist(LogAuditoriaEntity.builder().empresaId(user.getEmpresaId()).usuarioId(user.getId())
                .acao("VINCULAR_GOOGLE").entidadeAfetada("usuario").entidadeId(user.getId()).build());
        }
    }
}
