package br.com.obra360.application.model;

public record MedicaoFisicaAnexoConteudo(String nomeArquivo, String mime, byte[] conteudo) {
    public MedicaoFisicaAnexoConteudo {
        conteudo = conteudo.clone();
    }

    @Override
    public byte[] conteudo() {
        return conteudo.clone();
    }
}
