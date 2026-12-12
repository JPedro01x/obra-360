package br.com.obra360.infrastructure.persistence.adapter;

import br.com.obra360.application.port.out.CadastroUsuarioPort;
import br.com.obra360.application.service.LicencaService;
import br.com.obra360.application.service.OperacaoService;
import br.com.obra360.domain.entity.UsuarioEntity;
import br.com.obra360.domain.repository.UsuarioRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
public class CadastroUsuarioJpaAdapter implements CadastroUsuarioPort {
    private final UsuarioRepository usuarios;
    private final PasswordEncoder encoder;
    private final OperacaoService operacao;
    private final LicencaService licenca;

    public CadastroUsuarioJpaAdapter(UsuarioRepository usuarios, PasswordEncoder encoder,
        OperacaoService operacao, LicencaService licenca) {
        this.usuarios = usuarios;
        this.encoder = encoder;
        this.operacao = operacao;
        this.licenca = licenca;
    }

    @Override
    @Transactional
    public Usuario criar(Long empresaId, Long autorId, String nome, String email, String senha,
        String perfil, Boolean ativo) {
        if (!Boolean.FALSE.equals(ativo)) licenca.user(empresaId, false);
        var usuario = usuarios.save(UsuarioEntity.builder().empresaId(empresaId).nome(nome).email(email)
            .senhaHash(encoder.encode(senha)).perfil(perfil).ativo(ativo).tentativasLoginFalhas(0).build());
        operacao.audit("CRIAR_USUARIO", "usuario", usuario.getId(), autorId);
        return new Usuario(usuario.getId(), usuario.getEmpresaId(), usuario.getEmail(), usuario.getNome(),
            usuario.getPerfil(), usuario.getAtivo(), usuario.getTentativasLoginFalhas(), usuario.getBloqueadoAte(),
            usuario.getDataCriacao(), usuario.isExigeTrocaSenha(), usuario.isGoogleLoginAutorizado(), usuario.getVersaoCredencial());
    }
}
