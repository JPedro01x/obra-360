package br.com.obra360.application.model;

public record NovoAcessoExterno(
        Long usuarioId,
        Long projetoObraId,
        Long unidadeImobiliariaId,
        Long fornecedorB2bId) {
}
