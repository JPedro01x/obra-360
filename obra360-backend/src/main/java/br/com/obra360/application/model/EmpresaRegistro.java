package br.com.obra360.application.model;

import java.time.OffsetDateTime;

public record EmpresaRegistro(Long id, String cnpj, String razaoSocial, String nomeFantasia,
    String ambienteDados, OffsetDateTime dataCriacao) {}
