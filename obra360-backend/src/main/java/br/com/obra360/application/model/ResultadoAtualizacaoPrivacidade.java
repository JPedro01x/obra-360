package br.com.obra360.application.model;

public sealed interface ResultadoAtualizacaoPrivacidade permits ResultadoAtualizacaoPrivacidade.Salvo,
    ResultadoAtualizacaoPrivacidade.UsuarioForaDaEmpresa, ResultadoAtualizacaoPrivacidade.AceiteObrigatorio {
    record Salvo(PreferenciasPrivacidade preferencias) implements ResultadoAtualizacaoPrivacidade {}
    record UsuarioForaDaEmpresa() implements ResultadoAtualizacaoPrivacidade {}
    record AceiteObrigatorio() implements ResultadoAtualizacaoPrivacidade {}
}
