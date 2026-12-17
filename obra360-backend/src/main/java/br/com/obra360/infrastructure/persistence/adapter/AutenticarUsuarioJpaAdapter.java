package br.com.obra360.infrastructure.persistence.adapter;

import br.com.obra360.application.model.CredenciaisLogin;
import br.com.obra360.application.model.ResultadoLogin;
import br.com.obra360.application.model.SessaoLogin;
import br.com.obra360.application.port.out.AutenticarUsuarioPort;
import br.com.obra360.domain.entity.UsuarioEntity;
import br.com.obra360.domain.repository.UsuarioRepository;
import br.com.obra360.infrastructure.security.BruteForceProtectionService;
import br.com.obra360.infrastructure.security.JwtService;
import br.com.obra360.infrastructure.security.SessionRefreshService;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;

@Repository
public class AutenticarUsuarioJpaAdapter implements AutenticarUsuarioPort {
    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final BruteForceProtectionService bruteForce;
    private final SessionRefreshService refreshSessions;
    private final EntityManager entityManager;

    public AutenticarUsuarioJpaAdapter(UsuarioRepository usuarioRepository, PasswordEncoder passwordEncoder,
            JwtService jwtService, BruteForceProtectionService bruteForce,
            SessionRefreshService refreshSessions, EntityManager entityManager) {
        this.usuarioRepository = usuarioRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.bruteForce = bruteForce;
        this.refreshSessions = refreshSessions;
        this.entityManager = entityManager;
    }

    @Override
    @Transactional
    public ResultadoLogin autenticar(CredenciaisLogin credenciais) {
        String clientIp = credenciais.ipCliente();
        if (bruteForce.isIpBloqueado(clientIp)) return ResultadoLogin.ipBloqueado();

        var optUser = usuarioRepository.findByEmailIgnoreCase(credenciais.email().trim());
        if (optUser.isPresent()) {
            UsuarioEntity user = optUser.get();
            // Recarrega sob lock para serializar falhas concorrentes por conta.
            entityManager.refresh(user, LockModeType.PESSIMISTIC_WRITE);
            OffsetDateTime now = OffsetDateTime.now();
            boolean blocked = user.getBloqueadoAte() != null && user.getBloqueadoAte().isAfter(now);
            if (!blocked && user.getBloqueadoAte() != null) {
                user.setBloqueadoAte(null);
                user.setTentativasLoginFalhas(0);
            }
            if (!blocked && Boolean.TRUE.equals(user.getAtivo()) && user.getEmpresaId() != null &&
                user.getSenhaHash() != null && passwordEncoder.matches(credenciais.senha(), user.getSenhaHash()) &&
                (credenciais.perfil() == null || credenciais.perfil().isBlank() || user.getPerfil().equals(credenciais.perfil()))) {
                user.setTentativasLoginFalhas(0);
                user.setBloqueadoAte(null);
                String token = jwtService.issue(user);
                String refreshToken = refreshSessions.issue(token);
                bruteForce.registrarSucessoLogin(clientIp);
                return ResultadoLogin.autenticado(new SessaoLogin(token, refreshToken, user.getId(),
                    user.getEmpresaId(), user.getNome(), user.getEmail(), user.getPerfil()));
            }
            if (!blocked && Boolean.TRUE.equals(user.getAtivo())) {
                int failures = Math.min(5, (user.getTentativasLoginFalhas() == null ? 0 : user.getTentativasLoginFalhas()) + 1);
                user.setTentativasLoginFalhas(failures);
                if (failures >= 5) user.setBloqueadoAte(now.plusMinutes(15));
            }
        }
        bruteForce.registrarFalhaLogin(clientIp);
        return ResultadoLogin.falha();
    }
}
