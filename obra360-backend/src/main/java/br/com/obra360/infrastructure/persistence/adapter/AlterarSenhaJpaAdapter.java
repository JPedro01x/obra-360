package br.com.obra360.infrastructure.persistence.adapter;

import br.com.obra360.application.port.out.AlterarSenhaPort;
import br.com.obra360.application.service.OperacaoService;
import br.com.obra360.domain.entity.UsuarioEntity;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Repository
public class AlterarSenhaJpaAdapter implements AlterarSenhaPort {
    private final EntityManager entityManager;
    private final PasswordEncoder passwordEncoder;
    private final OperacaoService operacao;

    public AlterarSenhaJpaAdapter(EntityManager entityManager, PasswordEncoder passwordEncoder, OperacaoService operacao) {
        this.entityManager = entityManager;
        this.passwordEncoder = passwordEncoder;
        this.operacao = operacao;
    }

    @Override
    @Transactional
    public void alterar(long usuarioId, String senhaAtual, String novaSenha) {
        var usuario = entityManager.find(UsuarioEntity.class, usuarioId, LockModeType.PESSIMISTIC_WRITE);
        if (usuario == null) throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        if (!passwordEncoder.matches(senhaAtual, usuario.getSenhaHash())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Senha atual incorreta.");
        }
        if (novaSenha.getBytes(java.nio.charset.StandardCharsets.UTF_8).length > 72) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Senha excede o limite em bytes.");
        }
        if (passwordEncoder.matches(novaSenha, usuario.getSenhaHash())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Escolha uma senha diferente da atual.");
        }
        usuario.setSenhaHash(passwordEncoder.encode(novaSenha));
        usuario.setVersaoCredencial(usuario.getVersaoCredencial() + 1);
        usuario.setExigeTrocaSenha(false);
        operacao.audit("ALTERAR_SENHA", "usuario", usuario.getId(), usuario.getId());
    }
}
