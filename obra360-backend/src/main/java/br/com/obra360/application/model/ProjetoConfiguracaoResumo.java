package br.com.obra360.application.model;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

public record ProjetoConfiguracaoResumo(Map<String, Object> dados) {
    public ProjetoConfiguracaoResumo {
        dados = Collections.unmodifiableMap(new LinkedHashMap<>(dados));
    }
}
