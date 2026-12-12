package br.com.obra360.application.service;

import br.com.obra360.application.port.out.EntradaEstoqueLegadaPort;
import br.com.obra360.application.port.out.EntradaEstoqueLegadaPort.Entrada;
import br.com.obra360.application.port.out.EntradaEstoqueLegadaPort.Movimentacao;
import br.com.obra360.domain.exception.NfeInvalidaException;
import br.com.obra360.domain.service.ValidadorSefazDomainService;

public record EstoqueService(EntradaEstoqueLegadaPort estoque, ValidadorSefazDomainService validador) {
    public Movimentacao processarEntradaNfe(Long empresaId, Entrada entrada, Long usuarioId) {
        if (!validador.validarChaveNfe44Digitos(entrada.chaveNfe44Digitos())) {
            throw new NfeInvalidaException("A chave NFe de 44 dígitos '" + entrada.chaveNfe44Digitos()
                + "' é inválida perante a SEFAZ (Falha no Dígito Verificador Módulo 11).");
        }
        return estoque.registrar(empresaId, usuarioId, entrada);
    }
}
