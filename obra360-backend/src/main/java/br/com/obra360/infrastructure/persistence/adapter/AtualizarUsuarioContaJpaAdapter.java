package br.com.obra360.infrastructure.persistence.adapter;

import br.com.obra360.application.model.AtualizacaoContaUsuario;
import br.com.obra360.application.model.UsuarioContaAtualizado;
import br.com.obra360.application.port.out.AtualizarUsuarioContaPort;
import br.com.obra360.application.service.LicencaService;
import br.com.obra360.application.service.OperacaoService;
import br.com.obra360.domain.entity.EmpresaEntity;
import br.com.obra360.domain.entity.UsuarioEntity;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.Set;

@Repository
public class AtualizarUsuarioContaJpaAdapter implements AtualizarUsuarioContaPort {
    private static final Set<String> ALLOWED_PROFILES = Set.of("SUPER_ADMIN", "RH", "GERENTE_OBRA", "ENGENHEIRO",
        "ARQUITETO", "MESTRE_OBRA", "ALMOXARIFE", "FINANCEIRO", "AUDITOR", "INCORPORADOR", "CLIENTE",
        "FORNECEDOR", "CORRETOR", "LOCADOR_MAQUINAS", "INVESTIDOR", "COLABORADOR");
    private final EntityManager entityManager;
    private final PasswordEncoder passwordEncoder;
    private final LicencaService licenca;
    private final OperacaoService operacao;

    public AtualizarUsuarioContaJpaAdapter(EntityManager entityManager, PasswordEncoder passwordEncoder,
            LicencaService licenca, OperacaoService operacao) {
        this.entityManager = entityManager;
        this.passwordEncoder = passwordEncoder;
        this.licenca = licenca;
        this.operacao = operacao;
    }

    @Override
    @Transactional
    public UsuarioContaAtualizado atualizar(long empresaId, long atorId, long usuarioId, AtualizacaoContaUsuario request) {
        entityManager.find(EmpresaEntity.class, empresaId, LockModeType.PESSIMISTIC_WRITE);
        var user = entityManager.find(UsuarioEntity.class, usuarioId, LockModeType.PESSIMISTIC_WRITE);
        if (user == null || !empresaIdEquals(user.getEmpresaId(), empresaId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
        if (!ALLOWED_PROFILES.contains(request.perfil())) throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        if (user.getId().equals(atorId) && (!Boolean.TRUE.equals(request.ativo()) || !"SUPER_ADMIN".equals(request.perfil()))) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Não é possível remover seu próprio acesso administrativo.");
        }
        if (Boolean.TRUE.equals(request.ativo()) && !Boolean.TRUE.equals(user.getAtivo())) licenca.user(empresaId, false);

        String email = request.email().trim().toLowerCase(Locale.ROOT);
        if (!user.getEmail().equalsIgnoreCase(email)) {
            user.setGoogleSubject(null);
            user.setGoogleLoginAutorizado(false);
        }
        if (request.googleLoginAutorizado() != null) {
            user.setGoogleLoginAutorizado(request.googleLoginAutorizado() && Boolean.TRUE.equals(request.ativo()));
        }
        if (!Boolean.TRUE.equals(request.ativo())) user.setGoogleLoginAutorizado(false);
        user.setNome(request.nome().trim());
        user.setEmail(email);
        user.setPerfil(request.perfil());
        user.setAtivo(request.ativo());
        if (request.novaSenha() != null && !request.novaSenha().isBlank()) {
            if (request.novaSenha().length() < 12 || request.novaSenha().getBytes(StandardCharsets.UTF_8).length > 72) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
            }
            user.setSenhaHash(passwordEncoder.encode(request.novaSenha()));
            user.setTentativasLoginFalhas(0);
            user.setBloqueadoAte(null);
        }
        user.setVersaoCredencial(user.getVersaoCredencial() + 1);
        operacao.audit("ATUALIZAR_USUARIO", "usuario", usuarioId, atorId);
        return new UsuarioContaAtualizado(user.getId(), user.getEmpresaId(), user.getEmail(), user.getNome(), user.getPerfil(),
            user.getAtivo(), user.isGoogleLoginAutorizado(), user.getVersaoCredencial(), user.isExigeTrocaSenha(),
            user.getTentativasLoginFalhas(), user.getBloqueadoAte(), user.getDataCriacao());
    }

    private boolean empresaIdEquals(Long userEmpresaId, long empresaId) {
        return userEmpresaId != null && userEmpresaId.equals(empresaId);
    }
}
