package br.com.obra360.infrastructure.persistence.adapter;

import br.com.obra360.application.port.out.LoginPort;
import br.com.obra360.domain.entity.UsuarioEntity;
import br.com.obra360.domain.repository.UsuarioRepository;
import br.com.obra360.infrastructure.security.BruteForceProtectionService;
import br.com.obra360.infrastructure.security.JwtService;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import java.time.OffsetDateTime;
import java.util.Optional;
import java.util.function.Function;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
public class LoginJpaAdapter implements LoginPort {
    private final UsuarioRepository usuarios;
    private final EntityManager em;
    private final PasswordEncoder encoder;
    private final JwtService tokens;
    private final BruteForceProtectionService bruteForce;

    public LoginJpaAdapter(UsuarioRepository usuarios, EntityManager em, PasswordEncoder encoder,
        JwtService tokens, BruteForceProtectionService bruteForce) {
        this.usuarios = usuarios;
        this.em = em;
        this.encoder = encoder;
        this.tokens = tokens;
        this.bruteForce = bruteForce;
    }

    @Override
    @Transactional
    public <T> Optional<T> comContaBloqueadaParaAtualizacao(String email, Function<Credencial, T> acao) {
        return usuarios.findByEmailIgnoreCase(email).map(usuario -> {
            // Refresh under lock so concurrent attempts share the same account budget.
            em.refresh(usuario, LockModeType.PESSIMISTIC_WRITE);
            return acao.apply(new CredencialJpa(usuario));
        });
    }

    @Override public boolean ipBloqueado(String ip) {
        return bruteForce.isIpBloqueado(ip);
    }

    @Override public void registrarFalhaIp(String ip) {
        bruteForce.registrarFalhaLogin(ip);
    }

    @Override public void registrarSucessoIp(String ip) {
        bruteForce.registrarSucessoLogin(ip);
    }

    private class CredencialJpa implements Credencial {
        private final UsuarioEntity usuario;

        CredencialJpa(UsuarioEntity usuario) {
            this.usuario = usuario;
        }

        @Override public Conta conta() {
            Integer falhas = usuario.getTentativasLoginFalhas();
            return new Conta(usuario.getId(), usuario.getEmpresaId(), usuario.getNome(), usuario.getEmail(),
                usuario.getPerfil(), Boolean.TRUE.equals(usuario.getAtivo()), falhas == null ? 0 : falhas,
                usuario.getBloqueadoAte());
        }

        @Override public boolean confereSenha(String senha) {
            return usuario.getSenhaHash() != null && encoder.matches(senha, usuario.getSenhaHash());
        }

        @Override public void registrarFalhas(int falhas, OffsetDateTime bloqueadaAte) {
            usuario.setTentativasLoginFalhas(falhas);
            usuario.setBloqueadoAte(bloqueadaAte);
        }

        @Override public String emitirToken() {
            return tokens.issue(usuario);
        }
    }
}
