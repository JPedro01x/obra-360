package br.com.obra360.application.usecase;

import br.com.obra360.application.port.out.CadastroUsuarioPort;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;

public record CadastrarUsuario(CadastroUsuarioPort port) {
    private static final Set<String> PERFIS = Set.of("SUPER_ADMIN", "RH", "GERENTE_OBRA", "ENGENHEIRO",
        "MESTRE_OBRA", "ALMOXARIFE", "FINANCEIRO", "AUDITOR", "ARQUITETO", "INCORPORADOR",
        "CLIENTE", "FORNECEDOR", "LOCADOR_MAQUINAS", "CORRETOR", "INVESTIDOR", "COLABORADOR");

    public Optional<CadastroUsuarioPort.Usuario> executar(Long empresaId, Long autorId, String nome,
        String email, String senha, String perfil, Boolean ativo) {
        if (senha == null || senha.length() < 12 || senha.getBytes(StandardCharsets.UTF_8).length > 72
            || nome == null || nome.isBlank()
            || email == null || !email.matches("[^\\s@]+@[^\\s@]+\\.[^\\s@]+")
            || perfil == null || !PERFIS.contains(perfil)) {
            return Optional.empty();
        }
        return Optional.of(port.criar(empresaId, autorId, nome, email.trim().toLowerCase(Locale.ROOT),
            senha, perfil, ativo));
    }
}
