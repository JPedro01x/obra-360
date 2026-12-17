package br.com.obra360.infrastructure.persistence.adapter;

import br.com.obra360.application.model.NovaContaUsuario;
import br.com.obra360.application.model.UsuarioContaCriada;
import br.com.obra360.application.port.out.CriarContaUsuarioPort;
import br.com.obra360.application.service.LicencaService;
import br.com.obra360.application.service.OperacaoService;
import br.com.obra360.domain.entity.UsuarioEntity;
import br.com.obra360.domain.repository.UsuarioRepository;
import jakarta.persistence.EntityManager;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;

@Repository
public class CriarContaUsuarioJpaAdapter implements CriarContaUsuarioPort {
    private final UsuarioRepository usuarios;
    private final PasswordEncoder passwordEncoder;
    private final LicencaService licenca;
    private final OperacaoService operacao;
    private final EntityManager entityManager;

    public CriarContaUsuarioJpaAdapter(UsuarioRepository usuarios, PasswordEncoder passwordEncoder,
            LicencaService licenca, OperacaoService operacao, EntityManager entityManager) {
        this.usuarios = usuarios;
        this.passwordEncoder = passwordEncoder;
        this.licenca = licenca;
        this.operacao = operacao;
        this.entityManager = entityManager;
    }

    @Override
    @Transactional
    public UsuarioContaCriada criar(long empresaId, long atorId, NovaContaUsuario conta) {
        if (!Boolean.FALSE.equals(conta.ativo())) licenca.user(empresaId, false);
        UsuarioEntity usuario = UsuarioEntity.builder().id(null).empresaId(empresaId)
            .nome(conta.nome()).email(conta.email().trim().toLowerCase(Locale.ROOT))
            .senhaHash(passwordEncoder.encode(conta.senhaInicial())).perfil(conta.perfil())
            .ativo(conta.ativo()).versaoCredencial(0).googleSubject(null).googleLoginAutorizado(false)
            .bloqueadoAte(null).tentativasLoginFalhas(0).dataCriacao(null).build();
        UsuarioEntity saved = usuarios.save(usuario);
        entityManager.flush();
        operacao.audit("CRIAR_USUARIO", "usuario", saved.getId(), atorId);
        return new UsuarioContaCriada(saved.getId(), saved.getEmpresaId(), saved.getEmail(), saved.getNome(),
            saved.getPerfil(), saved.getAtivo(), saved.isGoogleLoginAutorizado(), saved.getVersaoCredencial(),
            saved.isExigeTrocaSenha(), saved.getTentativasLoginFalhas(), saved.getBloqueadoAte(), saved.getDataCriacao());
    }
}
