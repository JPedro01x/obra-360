package br.com.obra360.infrastructure.persistence.adapter;

import br.com.obra360.application.port.out.ContaPort;
import br.com.obra360.application.service.LicencaService;
import br.com.obra360.application.service.OperacaoService;
import br.com.obra360.domain.entity.EmpresaEntity;
import br.com.obra360.domain.entity.UsuarioEntity;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
@RequiredArgsConstructor
public class ContaJpaAdapter implements ContaPort {
    private final EntityManager em;
    private final PasswordEncoder encoder;
    private final OperacaoService operations;
    private final LicencaService licenca;

    @Override
    @Transactional
    public Senha alterarSenha(Long usuarioId, String senhaAtual, String novaSenha) {
        var user = em.find(UsuarioEntity.class, usuarioId, LockModeType.PESSIMISTIC_WRITE);
        if (user == null) return Senha.USUARIO_AUSENTE;
        if (!encoder.matches(senhaAtual, user.getSenhaHash())) return Senha.ATUAL_INCORRETA;
        if (encoder.matches(novaSenha, user.getSenhaHash())) return Senha.REPETIDA;
        user.setSenhaHash(encoder.encode(novaSenha));
        user.setVersaoCredencial(user.getVersaoCredencial() + 1);
        user.setExigeTrocaSenha(false);
        operations.audit("ALTERAR_SENHA", "usuario", user.getId(), user.getId());
        return Senha.ALTERADA;
    }

    @Override
    @Transactional
    public ResultadoAtualizacao atualizarUsuario(Long empresaId, Long usuarioId, Long autorId, String nome, String email,
                                                  String perfil, boolean ativo, String novaSenha,
                                                  Boolean googleLoginAutorizado) {
        em.find(EmpresaEntity.class, empresaId, LockModeType.PESSIMISTIC_WRITE);
        var user = em.find(UsuarioEntity.class, usuarioId, LockModeType.PESSIMISTIC_WRITE);
        if (user == null || !empresaId.equals(user.getEmpresaId()))
            return new ResultadoAtualizacao(Atualizacao.NAO_ENCONTRADO, null);
        if (user.getId().equals(autorId) && (!ativo || !"SUPER_ADMIN".equals(perfil)))
            return new ResultadoAtualizacao(Atualizacao.AUTOPROTECAO, null);
        if (ativo && !Boolean.TRUE.equals(user.getAtivo())) licenca.user(empresaId, false);

        if (!user.getEmail().equalsIgnoreCase(email)) {
            user.setGoogleSubject(null);
            user.setGoogleLoginAutorizado(false);
        }
        if (googleLoginAutorizado != null) user.setGoogleLoginAutorizado(googleLoginAutorizado && ativo);
        if (!ativo) user.setGoogleLoginAutorizado(false);
        user.setNome(nome);
        user.setEmail(email);
        user.setPerfil(perfil);
        user.setAtivo(ativo);
        if (novaSenha != null && !novaSenha.isBlank()) {
            user.setSenhaHash(encoder.encode(novaSenha));
            user.setTentativasLoginFalhas(0);
            user.setBloqueadoAte(null);
        }
        user.setVersaoCredencial(user.getVersaoCredencial() + 1);
        operations.audit("ATUALIZAR_USUARIO", "usuario", usuarioId, autorId);
        return new ResultadoAtualizacao(Atualizacao.ATUALIZADO, toUsuario(user));
    }

    private Usuario toUsuario(UsuarioEntity user) {
        return new Usuario(user.getId(), user.getEmpresaId(), user.getEmail(), user.getNome(), user.getPerfil(),
                user.getAtivo(), user.getTentativasLoginFalhas(), user.getBloqueadoAte(), user.getDataCriacao(),
                user.isExigeTrocaSenha(), user.isGoogleLoginAutorizado(), user.getVersaoCredencial());
    }
}
