package br.com.obra360.application.model;

public record ArquivoDocumentoProjeto(String nomeArquivo, byte[] conteudo) {
    public ArquivoDocumentoProjeto {
        conteudo = conteudo.clone();
    }

    @Override
    public byte[] conteudo() {
        return conteudo.clone();
    }
}
