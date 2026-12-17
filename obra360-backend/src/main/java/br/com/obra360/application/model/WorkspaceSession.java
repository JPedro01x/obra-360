package br.com.obra360.application.model;

import java.time.OffsetDateTime;

public record WorkspaceSession(Long id, String nome, String email, String perfil, EmpresaResumo empresa,
                               boolean exigeTrocaSenha, boolean googleVinculado) {
    public record EmpresaResumo(Long id, String cnpj, String razaoSocial, String nomeFantasia,
                                String ambienteDados, OffsetDateTime dataCriacao) {}
}
