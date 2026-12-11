package br.com.obra360.application.model;

public record NovoDocumentoProjetoUpload(
    long projetoObraId,
    Long documentoAnteriorId,
    String titulo,
    String tipoDocumento,
    String nomeArquivo,
    byte[] conteudo
) {
    public NovoDocumentoProjetoUpload {
        conteudo = conteudo.clone();
    }

    @Override
    public byte[] conteudo() {
        return conteudo.clone();
    }
}
