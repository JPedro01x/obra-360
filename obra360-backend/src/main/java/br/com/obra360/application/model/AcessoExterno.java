package br.com.obra360.application.model;

public record AcessoExterno(
        Long id,
        Long empresaId,
        Long usuarioId,
        String perfil,
        Long projetoObraId,
        Long unidadeImobiliariaId,
        Long fornecedorB2bId) {
}
