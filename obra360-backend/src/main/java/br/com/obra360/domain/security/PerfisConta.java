package br.com.obra360.domain.security;

import java.util.Set;

/** Shared policy for accounts that access only explicitly granted projects. */
public final class PerfisConta {
    private static final Set<String> EXTERNOS = Set.of(
        "CLIENTE", "FORNECEDOR", "CORRETOR", "LOCADOR_MAQUINAS", "INVESTIDOR");
    private PerfisConta() {}
    public static boolean externo(String perfil) {
        return perfil != null && EXTERNOS.contains(perfil);
    }
}
