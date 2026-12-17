package br.com.obra360.application.model;

import java.time.OffsetDateTime;

public record UsuarioContaAtualizado(Long id, Long empresaId, String email, String nome, String perfil,
                                     Boolean ativo, boolean googleLoginAutorizado, long versaoCredencial,
                                     boolean exigeTrocaSenha, Integer tentativasLoginFalhas,
                                     OffsetDateTime bloqueadoAte, OffsetDateTime dataCriacao) {}
