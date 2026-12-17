package br.com.obra360.application.model;

public record AtualizacaoContaUsuario(String nome, String email, String perfil, Boolean ativo,
                                      String novaSenha, Boolean googleLoginAutorizado) {}
