package br.com.obra360.application.port.out;

import java.time.OffsetDateTime;

public interface CadastroUsuarioPort {
    record Usuario(Long id, Long empresaId, String email, String nome, String perfil, Boolean ativo,
        int tentativasLoginFalhas, OffsetDateTime bloqueadoAte, OffsetDateTime dataCriacao,
        boolean exigeTrocaSenha, boolean googleLoginAutorizado, long versaoCredencial) {}

    Usuario criar(Long empresaId, Long autorId, String nome, String email, String senha, String perfil, Boolean ativo);
}
