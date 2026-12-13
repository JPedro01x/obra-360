package br.com.obra360.application.port.out;

import java.time.OffsetDateTime;

public interface ContaPort {
    record Usuario(Long id, Long empresaId, String email, String nome, String perfil, Boolean ativo,
                   int tentativasLoginFalhas, OffsetDateTime bloqueadoAte, OffsetDateTime dataCriacao,
                   boolean exigeTrocaSenha, boolean googleLoginAutorizado, long versaoCredencial) {}
    enum Senha { ALTERADA, USUARIO_AUSENTE, ATUAL_INCORRETA, REPETIDA }
    enum Atualizacao { ATUALIZADO, NAO_ENCONTRADO, AUTOPROTECAO }
    record ResultadoAtualizacao(Atualizacao status, Usuario usuario) {}

    Senha alterarSenha(Long usuarioId, String senhaAtual, String novaSenha);
    ResultadoAtualizacao atualizarUsuario(Long empresaId, Long usuarioId, Long autorId, String nome, String email,
                                          String perfil, boolean ativo, String novaSenha, Boolean googleLoginAutorizado);
}
