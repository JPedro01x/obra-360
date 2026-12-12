package br.com.obra360.application.port.out;

import java.util.Map;

public interface SefazConsultaPort {
    boolean disponivel();
    boolean pertenceAEmpresa(Long empresaId);
    Map<String, String> consultar(String chave);
}
