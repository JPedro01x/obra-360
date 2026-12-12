package br.com.obra360.application.usecase;

import br.com.obra360.application.port.out.SefazConsultaPort;
import br.com.obra360.domain.service.ValidadorSefazDomainService;
import java.util.Map;

public class ConsultarSefaz {
    private final SefazConsultaPort port;
    private final ValidadorSefazDomainService validator;

    public ConsultarSefaz(SefazConsultaPort port, ValidadorSefazDomainService validator) {
        this.port = port; this.validator = validator;
    }

    public boolean disponivel() { return port.disponivel(); }

    public Map<String, String> consultar(Long empresaId, String chave) {
        if (!port.disponivel()) throw new Falha(Codigo.INDISPONIVEL,
            "Consulta SEFAZ não configurada. Verifique certificado e endpoint.");
        if (!validator.validarChaveNfe44Digitos(chave)) throw new Falha(Codigo.INVALIDO, "Chave NF-e inválida.");
        if (!port.pertenceAEmpresa(empresaId)) throw new Falha(Codigo.PROIBIDO,
            "Certificado fiscal não vinculado à empresa autenticada.");
        return port.consultar(chave);
    }

    public enum Codigo { INVALIDO, PROIBIDO, INDISPONIVEL }
    public static class Falha extends RuntimeException {
        private final Codigo codigo;
        public Falha(Codigo codigo, String mensagem) { super(mensagem); this.codigo = codigo; }
        public Codigo codigo() { return codigo; }
    }
}
